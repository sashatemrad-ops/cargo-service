CREATE TABLE IF NOT EXISTS vans (
                                    email VARCHAR(100) PRIMARY KEY,
    owner_name VARCHAR(100) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    van_type VARCHAR(20) NOT NULL,
    van_name VARCHAR(100) NOT NULL,
    van_size VARCHAR(30) NOT NULL,
    base_price DOUBLE NOT NULL,
    licenses_count INT,
    client_balance DOUBLE NOT NULL,
    promo_code VARCHAR(50),
    promo_discount DOUBLE
    );

CREATE TABLE IF NOT EXISTS van_loaders (
                                           id INT AUTO_INCREMENT PRIMARY KEY,
                                           van_email VARCHAR(100) NOT NULL,
    loader_name VARCHAR(100) NOT NULL,
    price_per_hour DOUBLE NOT NULL,
    hours INT NOT NULL,
    expiration_date DATE NOT NULL,
    FOREIGN KEY (van_email) REFERENCES vans(email)
    );