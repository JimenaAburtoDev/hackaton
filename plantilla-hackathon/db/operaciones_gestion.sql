/* OPERACIONES DE GESTION (ejecutar de a una en SSMS para la demostracion) */
USE hackathon_db;
GO
/* Listado de activos */
SELECT * FROM dbo.estudiante WHERE estado = 1;
GO
/* Modificacion */
UPDATE dbo.estudiante
SET telefono = '999111222', fecha_actualizacion = SYSDATETIME()
WHERE id_estudiante = 1;
GO
/* Eliminacion logica */
UPDATE dbo.estudiante
SET estado = 0, fecha_eliminacion = SYSDATETIME()
WHERE id_estudiante = 10;
GO
/* Listado de eliminados */
SELECT * FROM dbo.estudiante WHERE estado = 0;
GO
/* Restauracion */
UPDATE dbo.estudiante
SET estado = 1, fecha_restauracion = SYSDATETIME()
WHERE id_estudiante = 10;
GO
