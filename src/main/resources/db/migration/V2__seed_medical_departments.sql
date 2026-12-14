INSERT INTO specializations (name, description)
SELECT 'Cardiology', 'Heart and cardiovascular care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Cardiology'));

INSERT INTO specializations (name, description)
SELECT 'Neurology', 'Brain, spine, and nervous system care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Neurology'));

INSERT INTO specializations (name, description)
SELECT 'Orthopedics', 'Bone, joint, and musculoskeletal care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Orthopedics'));

INSERT INTO specializations (name, description)
SELECT 'Dermatology', 'Skin, hair, and nail care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Dermatology'));

INSERT INTO specializations (name, description)
SELECT 'Pediatrics', 'Healthcare for infants, children, and adolescents'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Pediatrics'));

INSERT INTO specializations (name, description)
SELECT 'Gynecology', 'Reproductive and women''s health care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Gynecology'));

INSERT INTO specializations (name, description)
SELECT 'General Medicine', 'Primary care and general medical services'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('General Medicine'));

INSERT INTO specializations (name, description)
SELECT 'Ophthalmology', 'Eye and vision care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Ophthalmology'));

INSERT INTO specializations (name, description)
SELECT 'Dentistry', 'Oral and dental care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('Dentistry'));

INSERT INTO specializations (name, description)
SELECT 'ENT', 'Ear, nose, and throat care'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM specializations WHERE LOWER(name) = LOWER('ENT'));
