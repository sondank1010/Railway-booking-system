CREATE TYPE "station_type" AS ENUM (
	'RAILWAY',
	'BUS',
	'MIXED'
);

CREATE TYPE "transport_type" AS ENUM (
	'RAILWAY',
	'BUS'
);

CREATE TYPE "vehicle_type" AS ENUM (
	'TRAIN',
	'BUS'
);

CREATE TYPE "vehicle_status" AS ENUM (
	'ACTIVE',
	'MAINTENANCE',
	'INACTIVE'
);

CREATE TYPE "vehicle_section_type" AS ENUM (
	'COACH',
	'FLOOR',
	'CABIN'
);

CREATE TYPE "seat_type" AS ENUM (
	'SEAT',
	'BED'
);

CREATE TYPE "trip_status" AS ENUM (
	'DEPARTED',
	'ARRIVED',
	'CANCELLED',
	'BOARDING',
	'SCHEDULED'
);

CREATE TYPE "trip_seat_status" AS ENUM (
	'ACTIVE',
	'BLOCKED'
);

CREATE TYPE "booking_status" AS ENUM (
	'PENDING',
	'CONFIRMED',
	'EXPIRED',
	'CANCELLED'
);

CREATE TYPE "passenger_type" AS ENUM (
	'ADULT',
	'CHILDREN'
);

CREATE TYPE "ticket_status" AS ENUM (
	'HELD',
	'CONFIRMED',
	'RELEASED'
);

CREATE TYPE "payment_status" AS ENUM (
	'PENDING',
	'SUCCEEDED',
	'FAILED',
	'REFUNDED'
);

CREATE TABLE IF NOT EXISTS "station" (
	"id" UUID NOT NULL,
	"code" VARCHAR(30) NOT NULL,
	"name" VARCHAR(150) NOT NULL,
	"station_type" STATION_TYPE NOT NULL,
	"address" VARCHAR(255) DEFAULT null,
	"city" VARCHAR(100) NOT NULL,
	"is_active" BOOLEAN NOT NULL DEFAULT true,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ DEFAULT null,
	CONSTRAINT "pk_station" PRIMARY KEY ("id"),
	CONSTRAINT "uq_station_code" UNIQUE ("code")
);

CREATE INDEX "idx_station_active_name"
ON "station" ("is_active", "name");

CREATE TABLE IF NOT EXISTS "route" (
	"id" UUID NOT NULL,
	"code" VARCHAR(30) NOT NULL,
	"name" VARCHAR(150) NOT NULL,
	"transport_type" TRANSPORT_TYPE NOT NULL,
	"description" TEXT DEFAULT null,
	-- Co cho phep tao chuyen moi k?
	"is_active" BOOLEAN NOT NULL DEFAULT true,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ,
	CONSTRAINT "pk_route" PRIMARY KEY ("id"),
	CONSTRAINT "uq_route_code" UNIQUE ("code")
);

COMMENT ON COLUMN "route"."is_active" IS 'Co cho phep tao chuyen moi k?';

CREATE INDEX "idx_route_active_name"
ON "route" ("is_active", "name");

CREATE TABLE IF NOT EXISTS "route_stop" (
	"id" UUID NOT NULL,
	"route_id" UUID NOT NULL,
	"station_id" UUID NOT NULL,
	-- Bat dau tang tu  1, check xem dat ve dung khong, diem dung cua 1 route
	"stop_sequence" INTEGER NOT NULL,
	CONSTRAINT "pk_route_stop" PRIMARY KEY ("id"),
	CONSTRAINT "uq_route_stop_route_sequence"
		UNIQUE ("route_id", "stop_sequence"),
	CONSTRAINT "uq_route_stop_route_station"
		UNIQUE ("route_id", "station_id"),
	CONSTRAINT "ck_route_stop_sequence_positive"
		CHECK ("stop_sequence" > 0)
);

COMMENT ON COLUMN "route_stop"."stop_sequence" IS 'Bat dau tang tu  1, check xem dat ve dung khong, diem dung cua 1 route';

CREATE INDEX "idx_route_stop_station"
ON "route_stop" ("station_id");

CREATE TABLE IF NOT EXISTS "vehicle" (
	"id" UUID NOT NULL,
	"code" VARCHAR(40) NOT NULL,
	-- Ten hien thi
	"name" VARCHAR(100),
	"vehicle_type" VEHICLE_TYPE NOT NULL,
	"operator" VARCHAR(150),
	"status" VEHICLE_STATUS NOT NULL,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ,
	CONSTRAINT "pk_vehicle" PRIMARY KEY ("id"),
	CONSTRAINT "uq_vehicle_code" UNIQUE ("code")
);

COMMENT ON COLUMN "vehicle"."name" IS 'Ten hien thi';

CREATE INDEX "idx_vehicle_status_type"
ON "vehicle" ("status", "vehicle_type");

CREATE TABLE IF NOT EXISTS "vehicle_section" (
	"id" UUID NOT NULL,
	"vehicle_id" UUID NOT NULL,
	"code" VARCHAR(30) NOT NULL,
	"name" VARCHAR(100) NOT NULL,
	"section_type" VEHICLE_SECTION_TYPE NOT NULL,
	"display_order" INTEGER NOT NULL,
	CONSTRAINT "pk_vehicle_section" PRIMARY KEY ("id"),
	CONSTRAINT "uq_vehicle_section_vehicle_code"
		UNIQUE ("vehicle_id", "code"),
	CONSTRAINT "ck_vehicle_section_display_order_positive"
		CHECK ("display_order" > 0)
);

CREATE INDEX "idx_vehicle_section_vehicle_order"
ON "vehicle_section" ("vehicle_id", "display_order");

CREATE TABLE IF NOT EXISTS "seat_template" (
	"id" UUID NOT NULL,
	"section_id" UUID NOT NULL,
	"seat_label" VARCHAR(20) NOT NULL,
	"seat_class" VARCHAR(20) NOT NULL,
	"seat_type" SEAT_TYPE NOT NULL,
	"row_number" INTEGER,
	"column_number" INTEGER,
	"is_active" BOOLEAN NOT NULL DEFAULT true,
	CONSTRAINT "pk_seat_template" PRIMARY KEY ("id"),
	CONSTRAINT "uq_seat_template_section_label"
		UNIQUE ("section_id", "seat_label"),
	CONSTRAINT "ck_seat_template_row_positive"
		CHECK ("row_number" IS NULL OR "row_number" > 0),
	CONSTRAINT "ck_seat_template_column_positive"
		CHECK ("column_number" IS NULL OR "column_number" > 0)
);

CREATE INDEX "idx_seat_template_section_active"
ON "seat_template" ("section_id", "is_active");

CREATE TABLE IF NOT EXISTS "trip" (
	"id" UUID NOT NULL,
	"trip_code" VARCHAR(40) NOT NULL,
	"route_id" UUID NOT NULL,
	"vehicle_id" UUID NOT NULL,
	"departure_at" TIMESTAMPTZ NOT NULL,
	"arrival_at" TIMESTAMPTZ,
	"status" TRIP_STATUS NOT NULL,
	"booking_open_at" TIMESTAMPTZ,
	"booking_close_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ,
	CONSTRAINT "pk_trip" PRIMARY KEY ("id"),
	CONSTRAINT "uq_trip_code" UNIQUE ("trip_code"),
	CONSTRAINT "ck_trip_arrival_after_departure"
		CHECK ("arrival_at" IS NULL OR "arrival_at" > "departure_at"),
	CONSTRAINT "ck_trip_booking_window"
		CHECK (
			"booking_open_at" IS NULL
			OR "booking_close_at" IS NULL
			OR "booking_close_at" > "booking_open_at"
		)
);

CREATE INDEX "idx_trip_route_departure_status"
ON "trip" ("route_id", "departure_at", "status");

CREATE INDEX "idx_trip_vehicle_departure"
ON "trip" ("vehicle_id", "departure_at");

CREATE INDEX "idx_trip_status_departure"
ON "trip" ("status", "departure_at");

CREATE TABLE IF NOT EXISTS "trip_stop" (
	"id" UUID NOT NULL,
	"trip_id" UUID NOT NULL,
	"station_id" UUID NOT NULL,
	"stop_sequence" INTEGER NOT NULL,
	"arrive_at" TIMESTAMPTZ,
	"departure_at" TIMESTAMPTZ,
	CONSTRAINT "pk_trip_stop" PRIMARY KEY ("id"),
	CONSTRAINT "uq_trip_stop_trip_sequence"
		UNIQUE ("trip_id", "stop_sequence"),
	CONSTRAINT "ck_trip_stop_sequence_positive"
		CHECK ("stop_sequence" > 0),
	CONSTRAINT "ck_trip_stop_departure_not_before_arrival"
		CHECK (
			"arrive_at" IS NULL
			OR "departure_at" IS NULL
			OR "departure_at" >= "arrive_at"
		)
);

CREATE INDEX "idx_trip_stop_station_departure"
ON "trip_stop" ("station_id", "departure_at");

CREATE TABLE IF NOT EXISTS "trip_seat" (
	"id" UUID NOT NULL,
	"trip_id" UUID NOT NULL,
	"seat_template_id" UUID,
	"section_code" VARCHAR(30) NOT NULL,
	"seat_label" VARCHAR(20) NOT NULL,
	"seat_type" SEAT_TYPE NOT NULL,
	"status" TRIP_SEAT_STATUS NOT NULL,
	CONSTRAINT "pk_trip_seat" PRIMARY KEY ("id"),
	CONSTRAINT "uq_trip_seat_trip_label"
		UNIQUE ("trip_id", "seat_label"),
	CONSTRAINT "uq_trip_seat_trip_template"
		UNIQUE ("trip_id", "seat_template_id")
);

CREATE INDEX "idx_trip_seat_trip_section"
ON "trip_seat" ("trip_id", "section_code");

CREATE INDEX "idx_trip_seat_trip_status"
ON "trip_seat" ("trip_id", "status");

CREATE TABLE IF NOT EXISTS "trip_fare" (
	"id" UUID NOT NULL,
	"trip_id" UUID NOT NULL,
	"origin_stop_id" UUID NOT NULL,
	"destination_stop_id" UUID NOT NULL,
	"seat_class" VARCHAR(20) NOT NULL,
	"amount" NUMERIC(12,2),
	CONSTRAINT "pk_trip_fare" PRIMARY KEY ("id"),
	CONSTRAINT "uq_trip_fare_trip_segment_class"
		UNIQUE (
			"trip_id",
			"origin_stop_id",
			"destination_stop_id",
			"seat_class"
		),
	CONSTRAINT "ck_trip_fare_different_stops"
		CHECK ("origin_stop_id" <> "destination_stop_id"),
	CONSTRAINT "ck_trip_fare_amount_non_negative"
		CHECK ("amount" IS NULL OR "amount" >= 0)
);

CREATE TABLE IF NOT EXISTS "app_user" (
	"id" UUID NOT NULL,
	"external_subject" VARCHAR(150),
	"email" VARCHAR(255) NOT NULL,
	"phone" VARCHAR(30),
	"first_name" VARCHAR(150) NOT NULL,
	"last_name" VARCHAR(150) NOT NULL,
	"status" VARCHAR(20) NOT NULL,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ,
	CONSTRAINT "pk_app_user" PRIMARY KEY ("id"),
	CONSTRAINT "uq_app_user_external_subject" UNIQUE ("external_subject"),
	CONSTRAINT "uq_app_user_email" UNIQUE ("email"),
	CONSTRAINT "ck_app_user_status"
		CHECK ("status" IN ('ACTIVE', 'LOCKED', 'INACTIVE'))
);

CREATE TABLE IF NOT EXISTS "booking" (
	"id" UUID NOT NULL,
	"booking_code" VARCHAR(30) NOT NULL,
	"user_id" UUID NOT NULL,
	"status" BOOKING_STATUS NOT NULL,
	"total_amount" NUMERIC(12,2) NOT NULL,
	"expires_at" TIMESTAMPTZ,
	"confirmed_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ ,
	CONSTRAINT "pk_booking" PRIMARY KEY ("id"),
	CONSTRAINT "uq_booking_code" UNIQUE ("booking_code"),
	CONSTRAINT "ck_booking_total_amount_non_negative"
		CHECK ("total_amount" >= 0)
);

CREATE INDEX "idx_booking_user_created"
ON "booking" ("user_id", "created_at" DESC);

CREATE INDEX "idx_booking_status_expires"
ON "booking" ("status", "expires_at");

CREATE TABLE IF NOT EXISTS "booking_passenger" (
	"id" UUID NOT NULL,
	"booking_id" UUID NOT NULL,
	"first_name" VARCHAR(150) NOT NULL,
	"last_name" VARCHAR(150) NOT NULL,
	"identity_number" VARCHAR(150) NOT NULL,
	"passenger_type" PASSENGER_TYPE NOT NULL,
	"phone" VARCHAR(30),
	"email" VARCHAR(255),
	"created_at" TIMESTAMPTZ NOT NULL,
	CONSTRAINT "pk_booking_passenger" PRIMARY KEY ("id")
);

CREATE INDEX "idx_booking_passenger_booking"
ON "booking_passenger" ("booking_id");

CREATE TABLE IF NOT EXISTS "ticket" (
	"id" UUID NOT NULL,
	"booking_id" UUID NOT NULL,
	"passenger_id" UUID NOT NULL,
	"trip_id" UUID NOT NULL,
	"trip_seat_id" UUID NOT NULL,
	"origin_stop_id" UUID NOT NULL,
	"destination_stop_id" UUID NOT NULL,
	"origin_sequence" INTEGER NOT NULL,
	"destination_sequence" INTEGER NOT NULL,
	"seat_label" VARCHAR(20) NOT NULL,
	"price_amount" NUMERIC(12,2) NOT NULL,
	"status" TICKET_STATUS NOT NULL,
	"held_until" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ,
	CONSTRAINT "pk_ticket" PRIMARY KEY ("id"),
	CONSTRAINT "ck_ticket_segment_order"
		CHECK ("origin_sequence" < "destination_sequence"),
	CONSTRAINT "ck_ticket_price_amount_non_negative"
		CHECK ("price_amount" >= 0)
);

CREATE INDEX "idx_ticket_booking"
ON "ticket" ("booking_id");

CREATE INDEX "idx_ticket_trip_segment_status"
ON "ticket" (
	"trip_id",
	"origin_sequence",
	"destination_sequence",
	"status"
);

CREATE INDEX "idx_ticket_trip_seat_status"
ON "ticket" ("trip_seat_id", "status");

CREATE TABLE IF NOT EXISTS "payment" (
	"id" UUID NOT NULL,
	"booking_id" UUID NOT NULL,
	"provider" VARCHAR(30) NOT NULL,
	"idempotency_key" VARCHAR(150) NOT NULL,
	"amount" NUMERIC(12,2) NOT NULL,
	"status" PAYMENT_STATUS NOT NULL,
	"failure_reason" TEXT,
	"paid_at" TIMESTAMPTZ,
	"created_at" TIMESTAMPTZ NOT NULL,
	"updated_at" TIMESTAMPTZ,
	CONSTRAINT "pk_payment" PRIMARY KEY ("id"),
	CONSTRAINT "uq_payment_booking_idempotency"
		UNIQUE ("booking_id", "idempotency_key"),
	CONSTRAINT "ck_payment_amount_non_negative"
		CHECK ("amount" >= 0)
);

CREATE INDEX "idx_payment_booking_created"
ON "payment" ("booking_id", "created_at" DESC);

CREATE INDEX "idx_payment_status_created"
ON "payment" ("status", "created_at");

ALTER TABLE "route_stop"
ADD CONSTRAINT "fk_route_stop_route"
FOREIGN KEY("route_id") REFERENCES "route"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "route_stop"
ADD CONSTRAINT "fk_route_stop_station"
FOREIGN KEY("station_id") REFERENCES "station"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "vehicle_section"
ADD CONSTRAINT "fk_vehicle_section_vehicle"
FOREIGN KEY("vehicle_id") REFERENCES "vehicle"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "seat_template"
ADD CONSTRAINT "fk_seat_template_section"
FOREIGN KEY("section_id") REFERENCES "vehicle_section"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip"
ADD CONSTRAINT "fk_trip_route"
FOREIGN KEY("route_id") REFERENCES "route"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip"
ADD CONSTRAINT "fk_trip_vehicle"
FOREIGN KEY("vehicle_id") REFERENCES "vehicle"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_stop"
ADD CONSTRAINT "fk_trip_stop_trip"
FOREIGN KEY("trip_id") REFERENCES "trip"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_stop"
ADD CONSTRAINT "fk_trip_stop_station"
FOREIGN KEY("station_id") REFERENCES "station"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_seat"
ADD CONSTRAINT "fk_trip_seat_trip"
FOREIGN KEY("trip_id") REFERENCES "trip"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_seat"
ADD CONSTRAINT "fk_trip_seat_template"
FOREIGN KEY("seat_template_id") REFERENCES "seat_template"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_fare"
ADD CONSTRAINT "fk_trip_fare_trip"
FOREIGN KEY("trip_id") REFERENCES "trip"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_fare"
ADD CONSTRAINT "fk_trip_fare_origin_stop"
FOREIGN KEY("origin_stop_id") REFERENCES "trip_stop"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "trip_fare"
ADD CONSTRAINT "fk_trip_fare_destination_stop"
FOREIGN KEY("destination_stop_id") REFERENCES "trip_stop"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "booking"
ADD CONSTRAINT "fk_booking_user"
FOREIGN KEY("user_id") REFERENCES "app_user"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "booking_passenger"
ADD CONSTRAINT "fk_booking_passenger_booking"
FOREIGN KEY("booking_id") REFERENCES "booking"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "ticket"
ADD CONSTRAINT "fk_ticket_booking"
FOREIGN KEY("booking_id") REFERENCES "booking"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "ticket"
ADD CONSTRAINT "fk_ticket_passenger"
FOREIGN KEY("passenger_id") REFERENCES "booking_passenger"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "ticket"
ADD CONSTRAINT "fk_ticket_trip_seat"
FOREIGN KEY("trip_seat_id") REFERENCES "trip_seat"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "ticket"
ADD CONSTRAINT "fk_ticket_trip"
FOREIGN KEY("trip_id") REFERENCES "trip"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "ticket"
ADD CONSTRAINT "fk_ticket_origin_stop"
FOREIGN KEY("origin_stop_id") REFERENCES "trip_stop"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "ticket"
ADD CONSTRAINT "fk_ticket_destination_stop"
FOREIGN KEY("destination_stop_id") REFERENCES "trip_stop"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE "payment"
ADD CONSTRAINT "fk_payment_booking"
FOREIGN KEY("booking_id") REFERENCES "booking"("id")
ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE public.app_user
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER';

ALTER TABLE public.app_user
    ADD CONSTRAINT ck_app_user_role
    CHECK (role IN ('USER', 'ADMIN'));

-- Needed so UUID equality and integer-range overlap can share one GiST
-- exclusion constraint.
CREATE EXTENSION IF NOT EXISTS "btree_gist";

ALTER TABLE "ticket"
ADD CONSTRAINT "ex_ticket_no_overlapping_active_segments" 
EXCLUDE USING GIST (
	"trip_seat_id" WITH =,
	int4range("origin_sequence", "destination_sequence", '[)') WITH &&
)
WHERE ("status" IN ('HELD', 'CONFIRMED'));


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





