-- The EDITOR role becomes OPERATOR (F-08): it runs the screens day to day, content and devices
-- (media, playlists, assignment, screens, pairing). ORG_ADMIN keeps account administration.
-- Order matters: drop the old check before updating rows, add the new one after.

ALTER TABLE membership DROP CONSTRAINT membership_role_check;

UPDATE membership SET role = 'OPERATOR' WHERE role = 'EDITOR';

ALTER TABLE membership
  ADD CONSTRAINT membership_role_check CHECK (role IN ('ORG_ADMIN', 'OPERATOR', 'VIEWER'));
