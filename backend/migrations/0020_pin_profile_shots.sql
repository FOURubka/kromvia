UPDATE shares SET pinned = 1
WHERE kind = 'screenshot' AND pinned = 0 AND EXISTS (
  SELECT 1 FROM accounts a
  WHERE a.id = shares.account AND json_valid(a.profile) AND (
    json_extract(a.profile, '$.shot') = shares.code
    OR EXISTS (SELECT 1 FROM json_each(a.profile, '$.shots') WHERE value = shares.code)
  )
);
