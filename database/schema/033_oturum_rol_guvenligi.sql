USE kampus_dolabi;

ALTER TABLE oturumlar
ADD COLUMN oturum_rolu
VARCHAR(30) NOT NULL DEFAULT 'STUDENT'
AFTER kullanici_id,

ADD CONSTRAINT chk_oturum_rolu
CHECK (
    oturum_rolu IN (
        'STUDENT',
        'ADMIN',
        'SUPER_ADMIN'
    )
);