/* ============================================================
   PLANTILLA EVALUACION - SQL Server
   Ejecutable en SSMS (F5) y por sqlcmd. Es re-ejecutable.
   Para el examen: renombra categoria/producto y sus columnas.
   ============================================================ */
IF DB_ID('evaluacion') IS NULL
    CREATE DATABASE evaluacion;
GO
USE evaluacion;
GO

IF OBJECT_ID('dbo.producto','U') IS NOT NULL DROP TABLE dbo.producto;
IF OBJECT_ID('dbo.categoria','U') IS NOT NULL DROP TABLE dbo.categoria;
GO

/* ---------- TABLA MAESTRA ---------- */
CREATE TABLE dbo.categoria (
    id_categoria INT IDENTITY(1,1) NOT NULL,
    nombre       VARCHAR(100) NOT NULL,
    estado       BIT NOT NULL CONSTRAINT df_categoria_estado DEFAULT 1,  -- 1 activo, 0 eliminado logico
    CONSTRAINT pk_categoria PRIMARY KEY (id_categoria),
    CONSTRAINT uq_categoria_nombre UNIQUE (nombre)
);
GO

/* ---------- TABLA TRANSACCIONAL ---------- */
CREATE TABLE dbo.producto (
    id_producto  INT IDENTITY(1,1) NOT NULL,
    id_categoria INT NOT NULL,
    nombre       VARCHAR(150) NOT NULL,
    precio       DECIMAL(10,2) NOT NULL,
    fecha_reg    DATETIME NOT NULL CONSTRAINT df_producto_fecha DEFAULT GETDATE(),
    estado       BIT NOT NULL CONSTRAINT df_producto_estado DEFAULT 1,
    CONSTRAINT pk_producto PRIMARY KEY (id_producto),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES dbo.categoria(id_categoria),
    CONSTRAINT ck_producto_precio CHECK (precio >= 0)
);
GO

/* ---------- INSERCION: 10 registros en la maestra ---------- */
INSERT INTO dbo.categoria (nombre) VALUES
('Categoria 01'),('Categoria 02'),('Categoria 03'),('Categoria 04'),('Categoria 05'),
('Categoria 06'),('Categoria 07'),('Categoria 08'),('Categoria 09'),('Categoria 10');
GO

/* ---------- INSERCION: 12 registros en la transaccional ---------- */
INSERT INTO dbo.producto (id_categoria, nombre, precio) VALUES
(1,'Producto 01',10.50),(2,'Producto 02',20.00),(3,'Producto 03',15.75),(4,'Producto 04',8.30),
(5,'Producto 05',99.99),(6,'Producto 06',45.00),(7,'Producto 07',12.40),(8,'Producto 08',60.10),
(9,'Producto 09',5.25),(10,'Producto 10',33.00),(1,'Producto 11',18.90),(2,'Producto 12',27.60);
GO

/* ---------- VISTA CON JOIN ---------- */
CREATE OR ALTER VIEW dbo.vw_producto_detalle AS
SELECT p.id_producto, p.nombre, p.precio, p.fecha_reg,
       c.id_categoria, c.nombre AS categoria, p.estado
FROM dbo.producto p
INNER JOIN dbo.categoria c ON c.id_categoria = p.id_categoria;
GO

/* ---------- CONSULTAS CON JOIN ---------- */
SELECT * FROM dbo.vw_producto_detalle WHERE estado = 1;

SELECT c.nombre AS categoria, COUNT(p.id_producto) AS cantidad, SUM(p.precio) AS total
FROM dbo.categoria c
LEFT JOIN dbo.producto p ON p.id_categoria = c.id_categoria AND p.estado = 1
GROUP BY c.nombre;
GO

/* ---------- MODIFICACION, LISTADO, ELIMINACION LOGICA, RESTAURACION ---------- */
UPDATE dbo.producto SET nombre = 'Producto 01 (editado)', precio = 11.00 WHERE id_producto = 1;
SELECT * FROM dbo.producto WHERE estado = 1;                -- listado activos
UPDATE dbo.producto SET estado = 0 WHERE id_producto = 2;   -- eliminacion logica
SELECT * FROM dbo.producto WHERE estado = 0;                -- eliminados
UPDATE dbo.producto SET estado = 1 WHERE id_producto = 2;   -- restauracion
GO
