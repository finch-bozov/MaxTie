/* ============================================================
   Detailed per-attribute ratings (1..20) given by one player to another
   as part of match feedback. One row per (feedback rating, attribute).
   A player's attribute value is the average of all rows received; the
   OVR (0-100) is derived from those averages at read time.
   ============================================================ */

CREATE TABLE event_feedback_rating_attributes (
    rating_id  BIGINT       NOT NULL REFERENCES event_feedback_ratings(id) ON DELETE CASCADE,
    attribute  VARCHAR(30)  NOT NULL,
    value      SMALLINT     NOT NULL,
    PRIMARY KEY (rating_id, attribute),
    CONSTRAINT chk_attribute_value CHECK (value BETWEEN 1 AND 20)
);

CREATE INDEX idx_rating_attributes_attr ON event_feedback_rating_attributes(attribute);
