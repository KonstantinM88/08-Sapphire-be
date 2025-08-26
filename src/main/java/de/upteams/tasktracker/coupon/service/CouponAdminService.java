package de.upteams.tasktracker.coupon.service;

import de.upteams.tasktracker.coupon.model.CouponRequest;
import de.upteams.tasktracker.coupon.repository.CouponRequestRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CouponAdminService {

    private final CouponRequestRepository repository;

    @Transactional
    public void reject(UUID id, String reason) {
        CouponRequest r = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заявка не найдена: " + id));

        // если уже отклонена — ничего не делаем
        if (equalsStatus(r.getStatus(), "REJECTED")) return;

        // установить статус REJECTED (поддерживает String и enum)
        applyStatus(r, "REJECTED");

        // необязательная причина (сохраняется только если поле есть)
        setIfPresent(r, "rejectionReason", reason);

        repository.save(r);
    }

    @Transactional
    public void approve(UUID id, String note) {
        CouponRequest r = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заявка не найдена: " + id));

        // если уже одобрена — ничего не делаем
        if (equalsStatus(r.getStatus(), "APPROVED")) return;

        // установить статус APPROVED (поддерживает String и enum)
        applyStatus(r, "APPROVED");

        // опционально сохраним комментарий/время, если такие поля есть
        setIfPresent(r, "approverNote", note);
        setIfPresent(r, "approvedAt", Instant.now());

        repository.save(r);
    }

    /** Сравнивает текущий статус (String или enum) с ожидаемым значением. */
    private boolean equalsStatus(Object currentStatus, String expected) {
        return currentStatus != null
                && expected.equalsIgnoreCase(String.valueOf(currentStatus));
    }

    /**
     * Универсально выставляет статус. Поддерживает:
     *  - setStatus(Enum) — конвертирует строку в enum через Enum.valueOf(...)
     *  - setStatus(String)
     *  - прямую установку поля "status" (String), если сеттера нет
     */
    @SuppressWarnings({"rawtypes","unchecked"})
    private void applyStatus(Object target, String status) {
        // 1) Пробуем найти публичный сеттер setStatus(...)
        try {
            for (Method m : target.getClass().getMethods()) {
                if (!m.getName().equals("setStatus") || m.getParameterCount() != 1) continue;
                Class<?> t = m.getParameterTypes()[0];
                Object value = status;
                if (t.isEnum()) {
                    Class<? extends Enum> enumType = (Class<? extends Enum>) t.asSubclass(Enum.class);
                    value = Enum.valueOf(enumType, status); // EXPECTED: "APPROVED"/"REJECTED"
                } else if (t != String.class) {
                    // Попытка вызвать статический valueOf(String) у кастомного типа
                    try {
                        Method valueOf = t.getMethod("valueOf", String.class);
                        value = valueOf.invoke(null, status);
                    } catch (Exception ignored) { /* оставим value строкой */ }
                }
                m.invoke(target, value);
                return;
            }
        } catch (Exception ignored) {
            // перейдём к попытке прямой установки поля
        }

        // 2) Фолбэк: пробуем написать прямо в поле "status" строку
        setIfPresent(target, "status", status);
    }

    /** Безопасно выставляет значение в поле, если оно существует. */
    private void setIfPresent(Object bean, String fieldName, Object value) {
        if (value == null) return;
        try {
            Field f = bean.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(bean, value);
        } catch (NoSuchFieldException ignored) {
            // поля нет — пропускаем
        } catch (Exception e) {
            throw new RuntimeException("Не удалось установить поле " + fieldName, e);
        }
    }
}


