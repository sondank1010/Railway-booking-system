-- 1. Bộ cấp số riêng cho mã ticket.
CREATE SEQUENCE public.ticket_code_seq
    AS BIGINT
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;

-- 2. Bộ cấp số riêng cho mã booking.
CREATE SEQUENCE public.booking_code_seq
    AS BIGINT
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;

-- 3. Thêm cột, tạm thời cho phép NULL.
ALTER TABLE public.ticket
    ADD COLUMN ticket_code VARCHAR(30);

-- 4. Điền mã cho các ticket đã có.
-- Dùng cùng sequence mà ứng dụng sẽ sử dụng sau migration.
WITH numbered_tickets AS MATERIALIZED (
    SELECT
        id,
        nextval('public.ticket_code_seq')::text AS code_number
    FROM public.ticket
)
UPDATE public.ticket AS t
SET ticket_code =
    'TK-' || lpad(
        n.code_number,
        greatest(6, length(n.code_number)),
        '0'
    )
FROM numbered_tickets AS n
WHERE t.id = n.id;

-- 5. Sau khi dữ liệu cũ đã có mã, bắt buộc mã không được NULL.
ALTER TABLE public.ticket
    ALTER COLUMN ticket_code SET NOT NULL;

-- 6. Không cho phép mã trùng hoặc sai định dạng.
ALTER TABLE public.ticket
    ADD CONSTRAINT uq_ticket_code
        UNIQUE (ticket_code),
    ADD CONSTRAINT ck_ticket_code_format
        CHECK (ticket_code ~ '^TK-[0-9]{6,19}$');

-- 7. Nếu DB đã có booking theo dạng BK-000001,
-- đặt sequence vượt qua số lớn nhất đang tồn tại.
-- Các mã cũ khác định dạng được giữ nguyên.
SELECT setval(
    'public.booking_code_seq',
    greatest(
        coalesce(
            (
                SELECT max(substring(booking_code FROM 4)::bigint)
                FROM public.booking
                WHERE booking_code ~ '^BK-[0-9]{6,19}$'
            ),
            0
        ),
        1
    ),
    EXISTS (
        SELECT 1
        FROM public.booking
        WHERE booking_code ~ '^BK-[0-9]{6,19}$'
    )
);