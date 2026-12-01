/* ============================================================
   SCRIPT SQL SERVER - PLANTILLA HACKATHON
   Caso de ejemplo: MATRICULA ESCOLAR
   ADAPTAR: nombre de BD, tablas, columnas y datos segun el caso
   Es re-ejecutable (no duplica tablas ni datos)
   Cada tabla lleva 4 campos de auditoria:
   fecha_registro, fecha_actualizacion, fecha_eliminacion, fecha_restauracion
   + campo estado (1 = activo, 0 = eliminado logico)
   ============================================================ */
IF DB_ID('hackathon_db') IS NULL CREATE DATABASE hackathon_db;
GO
USE hackathon_db;
GO

/* ---------- TABLA MAESTRA 1 ---------- */
IF OBJECT_ID('dbo.grado', 'U') IS NULL
CREATE TABLE dbo.grado (
    id_grado            INT IDENTITY(1,1) NOT NULL,
    nombre              NVARCHAR(50)  NOT NULL,
    nivel               NVARCHAR(20)  NOT NULL,
    estado              BIT           NOT NULL CONSTRAINT df_grado_estado DEFAULT 1,
    fecha_registro      DATETIME2     NOT NULL CONSTRAINT df_grado_freg DEFAULT SYSDATETIME(),
    fecha_actualizacion DATETIME2     NULL,
    fecha_eliminacion   DATETIME2     NULL,
    fecha_restauracion  DATETIME2     NULL,
    CONSTRAINT pk_grado PRIMARY KEY (id_grado),
    CONSTRAINT uq_grado_nombre UNIQUE (nombre)
);
GO

/* ---------- TABLA MAESTRA 2 (la que tendra el CRUD completo) ---------- */
IF OBJECT_ID('dbo.estudiante', 'U') IS NULL
CREATE TABLE dbo.estudiante (
    id_estudiante       INT IDENTITY(1,1) NOT NULL,
    dni                 VARCHAR(8)    NOT NULL,
    nombres             NVARCHAR(100) NOT NULL,
    apellidos           NVARCHAR(100) NOT NULL,
    fecha_nacimiento    DATE          NOT NULL,
    correo              NVARCHAR(120) NULL,
    telefono            VARCHAR(9)    NULL,
    estado              BIT           NOT NULL CONSTRAINT df_est_estado DEFAULT 1,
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

/* ---------- DATOS INICIALES (minimo 10 en la maestra principal) ---------- */
IF NOT EXISTS (SELECT 1 FROM dbo.grado)
INSERT INTO dbo.grado (nombre, nivel) VALUES
(N'1ro Primaria', N'Primaria'),
(N'2do Primaria', N'Primaria'),
(N'3ro Primaria', N'Primaria'),
(N'1ro Secundaria', N'Secundaria'),
(N'2do Secundaria', N'Secundaria');
GO

IF NOT EXISTS (SELECT 1 FROM dbo.estudiante)
INSERT INTO dbo.estudiante (dni, nombres, apellidos, fecha_nacimiento, correo, telefono) VALUES
('70000001', N'Luis',    N'Mamani Quispe',   '2014-03-12', N'luis.mamani@correo.com',   '987000001'),
('70000002', N'Ana',     N'Torres Rojas',    '2013-07-21', N'ana.torres@correo.com',    '987000002'),
('70000003', N'Carlos',  N'Huaman Diaz',     '2012-11-05', N'carlos.huaman@correo.com', '987000003'),
('70000004', N'Maria',   N'Flores Vega',     '2014-01-30', N'maria.flores@correo.com',  '987000004'),
('70000005', N'Jose',    N'Castro Salas',    '2013-09-14', N'jose.castro@correo.com',   '987000005'),
('70000006', N'Lucia',   N'Rios Paredes',    '2012-05-18', N'lucia.rios@correo.com',    '987000006'),
('70000007', N'Pedro',   N'Soto Medina',     '2011-12-02', N'pedro.soto@correo.com',    '987000007'),
('70000008', N'Rosa',    N'Vargas Leon',     '2012-08-25', N'rosa.vargas@correo.com',   '987000008'),
('70000009', N'Miguel',  N'Ramos Cruz',      '2011-04-09', N'miguel.ramos@correo.com',  '987000009'),
('70000010', N'Sofia',   N'Paredes Luna',    '2011-10-27', N'sofia.paredes@correo.com', '987000010');
GO

IF NOT EXISTS (SELECT 1 FROM dbo.matricula)
INSERT INTO dbo.matricula (id_estudiante, id_grado, anio_academico, fecha_matricula, monto) VALUES
(1, 1, 2026, '2026-01-10', 350.00),
(2, 1, 2026, '2026-01-11', 350.00),
(3, 2, 2026, '2026-01-12', 350.00),
(4, 2, 2026, '2026-01-12', 350.00),
(5, 3, 2026, '2026-01-13', 380.00),
(6, 3, 2026, '2026-01-14', 380.00),
(7, 4, 2026, '2026-01-15', 420.00),
(8, 4, 2026, '2026-01-15', 420.00),
(9, 5, 2026, '2026-01-16', 450.00),
(10, 5, 2026, '2026-01-17', 450.00);
GO

/* ---------- VISTA CON JOINs (consumida por GET /api/matriculas) ---------- */
CREATE OR ALTER VIEW dbo.vw_matricula_detalle AS
SELECT  m.id_matricula,
        e.dni,
        e.nombres + N' ' + e.apellidos AS estudiante,
        g.nombre  AS grado,
        g.nivel,
        m.anio_academico,
        m.fecha_matricula,
        m.monto
FROM dbo.matricula m
INNER JOIN dbo.estudiante e ON e.id_estudiante = m.id_estudiante
INNER JOIN dbo.grado      g ON g.id_grado      = m.id_grado
WHERE m.estado = 1;
GO

/* ============================================================
   CONSULTAS DE DEMOSTRACION (copiar y ejecutar en SSMS)
   ============================================================ */

/* 1) INNER JOIN de 3 tablas */
SELECT m.id_matricula, e.dni, e.nombres, e.apellidos, g.nombre AS grado, m.monto
FROM dbo.matricula m
INNER JOIN dbo.estudiante e ON e.id_estudiante = m.id_estudiante
INNER JOIN dbo.grado g ON g.id_grado = m.id_grado
WHERE m.estado = 1 AND e.estado = 1;
GO

/* 2) LEFT JOIN: estudiantes sin matricula */
SELECT e.id_estudiante, e.dni, e.nombres, e.apellidos
FROM dbo.estudiante e
LEFT JOIN dbo.matricula m ON m.id_estudiante = e.id_estudiante AND m.estado = 1
WHERE m.id_matricula IS NULL AND e.estado = 1;
GO

/* 3) JOIN + GROUP BY: cantidad y monto por grado */
SELECT g.nombre AS grado, COUNT(m.id_matricula) AS total_matriculas, SUM(m.monto) AS monto_total
FROM dbo.grado g
LEFT JOIN dbo.matricula m ON m.id_grado = g.id_grado AND m.estado = 1
GROUP BY g.nombre
ORDER BY g.nombre;
GO

/* 4) Consultar la vista */
SELECT * FROM dbo.vw_matricula_detalle;
GO
