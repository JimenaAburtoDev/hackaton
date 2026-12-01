IF DB_ID('hackathon_db') IS NULL CREATE DATABASE hackathon_db;
GO
USE hackathon_db;
GO


/* ---------- TABLA ---------- */
IF OBJECT_ID('dbo.user', 'U') IS NULL
CREATE TABLE dbo.user (
    id_user             INT IDENTITY(1,1) NOT NULL,
    username            VARCHAR(100)  NOT NULL,
    Password            VARCHAR(255)  NOT NULL,
    status              BIT           NOT NULL CONSTRAINT df_grado_estado DEFAULT 1,
    fecha_registro      DATETIME2     NOT NULL CONSTRAINT df_grado_freg DEFAULT SYSDATETIME(),
    fecha_actualizacion DATETIME2     NULL,
    fecha_eliminacion   DATETIME2     NULL,
    fecha_restauracion  DATETIME2     NULL,
    CONSTRAINT pk_grado PRIMARY KEY (id_grado),
    CONSTRAINT uq_grado_nombre UNIQUE (nombre)
);
GO

/* ---------- TABLA MAESTRA  ---------- */
IF OBJECT_ID('dbo.addresssee', 'U') IS NULL
CREATE TABLE dbo.addressee (
    id_addressee        INT IDENTITY(1,1) NOT NULL,
    full_name           VARCHAR(200)    NOT NULL,
    paternal_surname    VARCHAR(200) NOT NULL,
    maternal_surname    VARCHAR(200) NOT NULL,
    document_type       VARCHAR (3)          NOT NULL,
    document_number     VARCHAR(20) NULL,
    email               VARCHAR(150)    NULL,
    address             VARCHAR (250)           NOT NULL CONSTRAINT df_est_estado DEFAULT 1,
    status              BIT
    fecha_registro      DATETIME2     NOT NULL CONSTRAINT df_est_freg DEFAULT SYSDATETIME(),
    fecha_actualizacion DATETIME2     NULL,
    fecha_eliminacion   DATETIME2     NULL,
    fecha_restauracion  DATETIME2     NULL,
    CONSTRAINT pk_estudiante PRIMARY KEY (id_estudiante),
    CONSTRAINT uq_estudiante_dni UNIQUE (dni),
    CONSTRAINT ck_estudiante_dni CHECK (LEN(dni) = 8)
);
GO

/* ---------- TABLA TRANSACCIONAL ---------- */
IF OBJECT_ID('dbo.matricula', 'U') IS NULL
CREATE TABLE dbo.matricula (
    id_matricula        INT IDENTITY(1,1) NOT NULL,
    id_estudiante       INT           NOT NULL,
    id_grado            INT           NOT NULL,
    anio_academico      INT           NOT NULL,
    fecha_matricula     DATE          NOT NULL,
    monto               DECIMAL(10,2) NOT NULL,
    estado              BIT           NOT NULL CONSTRAINT df_mat_estado DEFAULT 1,
    fecha_registro      DATETIME2     NOT NULL CONSTRAINT df_mat_freg DEFAULT SYSDATETIME(),
    fecha_actualizacion DATETIME2     NULL,
    fecha_eliminacion   DATETIME2     NULL,
    fecha_restauracion  DATETIME2     NULL,
    CONSTRAINT pk_matricula PRIMARY KEY (id_matricula),
    CONSTRAINT fk_matricula_estudiante FOREIGN KEY (id_estudiante) REFERENCES dbo.estudiante(id_estudiante),
    CONSTRAINT fk_matricula_grado      FOREIGN KEY (id_grado)      REFERENCES dbo.grado(id_grado),
    CONSTRAINT ck_matricula_monto CHECK (monto >= 0)
);
GO