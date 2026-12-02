export const up = async (queryInterface) => {
  await queryInterface.sequelize.query(`
    CREATE TABLE users (
      id CHAR(36) NOT NULL,
      first_name VARCHAR(50) NOT NULL,
      last_name VARCHAR(50) NOT NULL,
      username_email VARCHAR(255) NOT NULL,
      password_hash VARCHAR(255) NOT NULL,
      alerts BOOLEAN NOT NULL DEFAULT TRUE,
      notify_on_improvement BOOLEAN NOT NULL DEFAULT FALSE,
      notify_on_worsening BOOLEAN NOT NULL DEFAULT TRUE,
      min_urgency ENUM('low', 'medium', 'high', 'so_high') NOT NULL DEFAULT 'medium',
      location_latitude DECIMAL(9, 6) NOT NULL,
      location_longitude DECIMAL(9, 6) NOT NULL,
      city VARCHAR(100) NULL,
      country VARCHAR(100) NULL,
      created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
      updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
      PRIMARY KEY (id),
      CONSTRAINT uq_users_username_email UNIQUE (username_email),
      CONSTRAINT chk_users_latitude CHECK (location_latitude BETWEEN -90 AND 90),
      CONSTRAINT chk_users_longitude CHECK (location_longitude BETWEEN -180 AND 180)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
  `);
};

export const down = async (queryInterface) => {
  await queryInterface.dropTable('users');
};
