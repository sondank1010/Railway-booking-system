ALTER TABLE trip_seat ADD COLUMN seat_class varchar(20);
ALTER TABLE trip_seat ADD COLUMN row_number integer;
ALTER TABLE trip_seat ADD COLUMN column_number integer;

-- Existing trips inherit the best currently available layout once. Future
-- template edits no longer move seats or change the class of a trip snapshot.
UPDATE trip_seat ts
SET seat_class = st.seat_class,
    row_number = st.row_number,
    column_number = st.column_number
FROM seat_template st
WHERE ts.seat_template_id = st.id;
