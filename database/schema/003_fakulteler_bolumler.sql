USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS fakulteler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    universite_id INT NOT NULL,
    ad VARCHAR(200) NOT NULL,

    UNIQUE (universite_id, ad),

    FOREIGN KEY (universite_id)
        REFERENCES universiteler(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bolumler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    fakulte_id INT NOT NULL,
    ad VARCHAR(200) NOT NULL,

    UNIQUE (fakulte_id, ad),

    FOREIGN KEY (fakulte_id)
        REFERENCES fakulteler(id)
) ENGINE=InnoDB;