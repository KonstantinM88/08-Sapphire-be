package de.upteams.tasktracker.coupon.service;

import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import de.upteams.tasktracker.coupon.model.CouponRequest;
import de.upteams.tasktracker.coupon.model.RequestStatus;
import de.upteams.tasktracker.coupon.persistence.CouponRepository;
import de.upteams.tasktracker.coupon.repository.CouponRequestRepository;
import de.upteams.tasktracker.exception.handling.exceptions.common.RestApiException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Админ-сервис для управления заявками и купонами.
 */
@Service
@RequiredArgsConstructor
public class CouponAdminService {

    private final CouponRequestRepository requestRepository;
    private final CouponRepository couponRepository;

    /** Почта опциональна — если не сконфигурирована, отправку пропустим. */
    @Autowired(required = false)
    private JavaMailSender mailSender;

    /* ========================== LIST ========================== */

    /** Список всех купонов для админки. */
    @Transactional
    public List<Coupon> listCoupons() {
        // Сначала ближайшие к истечению, затем по дате выдачи
        return couponRepository.findAll(
                Sort.by(Sort.Order.asc("expireDate"), Sort.Order.asc("issuedDate"))
        );
    }

    /* ======================= REJECT / APPROVE ======================= */

    @Transactional
    public void reject(UUID id, String reason) {
        CouponRequest r = requestRepository.findById(id)
                .orElseThrow(() -> new RestApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));

        if (r.getStatus() == RequestStatus.REJECTED) return;

        applyStatus(r, "REJECTED");
        setIfPresent(r, "rejectionReason", reason);
        requestRepository.save(r);
    }

    @Transactional
    public void approve(UUID id, String note) {
        CouponRequest r = requestRepository.findById(id)
                .orElseThrow(() -> new RestApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));

        if (r.getStatus() == RequestStatus.APPROVED) return;

        applyStatus(r, "APPROVED");
        setIfPresent(r, "approverNote", note);
        setIfPresent(r, "approvedAt", java.time.Instant.now());
        requestRepository.save(r);
    }

    /* ======================== ISSUE (выслать) ======================== */

    /**
     * Выдаёт первый доступный купон (UNUSED, не просрочен) и отправляет код на email заявки.
     */
    @Transactional
    public String issue(UUID requestId) {
        CouponRequest r = requestRepository.findById(requestId)
                .orElseThrow(() -> new RestApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));

        if (r.getStatus() != RequestStatus.APPROVED) {
            throw new RestApiException(HttpStatus.CONFLICT, "Заявка должна быть в статусе APPROVED");
        }

        LocalDate today = LocalDate.now();

        Coupon coupon = couponRepository
                .findFirstByStatusAndExpireDateGreaterThanEqualOrderByIssuedDateAsc(
                        CouponStatus.UNUSED, today)
                .orElseThrow(() -> new RestApiException(
                        HttpStatus.CONFLICT, "Свободных купонов нет (импортируйте новые)")
                );

        coupon.setStatus(CouponStatus.USED);
        coupon.setUsedAt(LocalDateTime.now());       // время выдачи
        coupon.setIssuedToRequestId(requestId);      // кому выдали (ID заявки)
        couponRepository.save(coupon);

        String code = coupon.getCode();
        trySendEmail(r.getEmail(), code);

        // при желании можно записать в заявку:
        // setIfPresent(r, "issuedCode", code); requestRepository.save(r);

        return code;
    }

    /* ========================== IMPORT (CSV) ========================= */

    /** Результат импорта для ответа контроллеру. */
    public record ImportResult(int total, int created, int skipped) {}

    /**
     * Импорт купонов из CSV. Формат:
     * code,status(UNUSED|USED),issuedDate(YYYY-MM-DD),expireDate(YYYY-MM-DD)
     * Первая строка может быть заголовком.
     */
    @Transactional
    public ImportResult importCsv(MultipartFile file) {
        int total = 0, created = 0, skipped = 0;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            boolean headerProcessed = false;
            String line;

            List<Coupon> toSave = new ArrayList<>();
            Set<String> seenInFile = new HashSet<>();

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                // пропустить заголовок
                if (!headerProcessed) {
                    headerProcessed = true;
                    String low = line.toLowerCase(Locale.ROOT);
                    if (low.contains("code") && low.contains("status")) {
                        continue;
                    }
                }

                total++;

                String[] cols = line.split("[,;\\t]", -1);
                String code = safe(cols, 0);

                if (code.isBlank()) { skipped++; continue; }
                if (!seenInFile.add(code)) { skipped++; continue; } // дубль в файле

                String statusRaw = safe(cols, 1);
                CouponStatus status;
                try {
                    status = statusRaw.isBlank()
                            ? CouponStatus.UNUSED
                            : CouponStatus.valueOf(statusRaw.toUpperCase(Locale.ROOT));
                } catch (Exception e) {
                    status = CouponStatus.UNUSED;
                }

                LocalDate issued = parseDateOrDefault(safe(cols, 2), LocalDate.now());
                LocalDate expire = parseDateOrDefault(safe(cols, 3), issued.plusYears(1));

                // дубль в БД?
                if (couponRepository.findByCode(code).isPresent()) { skipped++; continue; }

                toSave.add(new Coupon(code, status, issued, expire));
            }

            if (!toSave.isEmpty()) {
                couponRepository.saveAll(toSave);
                created = toSave.size();
            }

            return new ImportResult(total, created, skipped);

        } catch (IOException e) {
            throw new RestApiException(HttpStatus.BAD_REQUEST,
                    "Не удалось прочитать файл: " + e.getMessage());
        }
    }

    /* ============================= Helpers ============================ */

    private static String safe(String[] cols, int idx) {
        return (idx >= 0 && idx < cols.length) ? cols[idx].trim() : "";
    }

    private static LocalDate parseDateOrDefault(String raw, LocalDate def) {
        if (raw == null || raw.isBlank()) return def;
        try {
            return LocalDate.parse(raw);
        } catch (Exception ignored) {
            return def;
        }
    }

    /** Универсально ставим статус (enum/String) через сеттер или поле. */
    @SuppressWarnings({"rawtypes","unchecked"})
    private void applyStatus(Object target, String status) {
        try {
            for (Method m : target.getClass().getMethods()) {
                if (!m.getName().equals("setStatus") || m.getParameterCount() != 1) continue;
                Class<?> t = m.getParameterTypes()[0];
                Object value = status;
                if (t.isEnum()) {
                    Class<? extends Enum> enumType = (Class<? extends Enum>) t.asSubclass(Enum.class);
                    value = Enum.valueOf(enumType, status);
                } else if (t != String.class) {
                    try {
                        Method valueOf = t.getMethod("valueOf", String.class);
                        value = valueOf.invoke(null, status);
                    } catch (Exception ignored) { }
                }
                m.invoke(target, value);
                return;
            }
        } catch (Exception ignored) { }
        setIfPresent(target, "status", status);
    }

    private void setIfPresent(Object bean, String fieldName, Object value) {
        if (value == null) return;
        try {
            Field f = bean.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(bean, value);
        } catch (NoSuchFieldException ignored) {
            // поля нет — пропустим
        } catch (Exception e) {
            throw new RuntimeException("Не удалось установить поле " + fieldName, e);
        }
    }

    private void trySendEmail(String to, String code) {
        if (mailSender == null) return;
        if (to == null || to.isBlank()) return;
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(to);
            msg.setSubject("Ваш купон");
            msg.setText("Здравствуйте!\n\nВаш купон: " + code + "\n\nХорошего дня!");
            mailSender.send(msg);
        } catch (Exception ignored) {
            // письмо не критично — не ломаем транзакцию
        }
    }
}
