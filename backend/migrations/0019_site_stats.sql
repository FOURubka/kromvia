CREATE TABLE site_hits (
  ts INTEGER NOT NULL,
  path TEXT NOT NULL,
  ref TEXT,
  vid TEXT NOT NULL,
  country TEXT,
  device TEXT NOT NULL,
  lang TEXT
);
CREATE INDEX site_hits_ts ON site_hits(ts);

CREATE TABLE counters (
  day TEXT NOT NULL,
  key TEXT NOT NULL,
  n INTEGER NOT NULL,
  PRIMARY KEY (day, key)
);
