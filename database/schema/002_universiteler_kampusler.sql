USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS universiteler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(200) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kampusler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    universite_id INT NOT NULL,
    ad VARCHAR(150) NOT NULL,

    UNIQUE (universite_id, ad),

    FOREIGN KEY (universite_id)
        REFERENCES universiteler(id)
) ENGINE=InnoDB;
