-- Who the patient is and whether the whole record is locked
CREATE TABLE patient (
  ihi            CHAR(16) PRIMARY KEY,
  record_locked  BOOLEAN NOT NULL DEFAULT FALSE
);
-- Organisations a patient has blocked
CREATE TABLE access_block (
  ihi  CHAR(16) NOT NULL REFERENCES patient,
  hpio CHAR(16) NOT NULL,
  PRIMARY KEY (ihi, hpio)
);
CREATE TABLE document (
  document_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  request_id    VARCHAR(64)  NOT NULL,
  ihi           CHAR(16)     NOT NULL REFERENCES patient,
  hpio          CHAR(16)     NOT NULL,
  hpii          CHAR(16)     NOT NULL,
  document_type VARCHAR(50)  NOT NULL,
  title         VARCHAR(200) NOT NULL,
  content       BYTEA        NOT NULL,
  sha256        CHAR(64)     NOT NULL,
  created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
  UNIQUE (hpio, request_id)          -- makes retries safe
);
CREATE TABLE medicare_summary (
  ihi        CHAR(16) NOT NULL REFERENCES patient,
  item_date  DATE NOT NULL,
  source     VARCHAR(10) NOT NULL,   -- MEDICARE or PBS
  description VARCHAR(200) NOT NULL
);
CREATE TABLE audit_event (
  id         BIGSERIAL PRIMARY KEY,
  event_time TIMESTAMPTZ NOT NULL DEFAULT now(),
  operation  VARCHAR(50),
  ihi        VARCHAR(64),
  hpio       VARCHAR(64),
  hpii       VARCHAR(64),
  outcome    VARCHAR(20) NOT NULL    -- SUCCESS, DENIED, REJECTED, ERROR
);
CREATE FUNCTION audit_is_append_only() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'audit_event is append-only'; END $$;
CREATE TRIGGER audit_no_change BEFORE UPDATE OR DELETE ON audit_event
  FOR EACH ROW EXECUTE FUNCTION audit_is_append_only();

-- Synthetic test data
INSERT INTO patient VALUES ('8003600000000015', false), ('8003600000000023', true);
INSERT INTO access_block VALUES ('8003600000000015', '8003620000000021');
INSERT INTO medicare_summary VALUES
  ('8003600000000015', '2026-11-02', 'MEDICARE', 'GP consultation'),
  ('8003600000000015', '2026-11-02', 'PBS', 'Amoxicillin 500 mg dispensed');
