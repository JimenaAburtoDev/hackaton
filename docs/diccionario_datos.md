# Diccionario de datos

## Tabla: categoria (maestra)
| Campo | Tipo | Nulo | Clave | Descripcion |
|---|---|---|---|---|
| id_categoria | INT IDENTITY | No | PK | Identificador |
| nombre | VARCHAR(100) | No | UQ | Nombre de la categoria |
| estado | BIT | No | | 1 activo, 0 eliminado logico |

## Tabla: producto (transaccional)
| Campo | Tipo | Nulo | Clave | Descripcion |
|---|---|---|---|---|
| id_producto | INT IDENTITY | No | PK | Identificador |
| id_categoria | INT | No | FK -> categoria | Categoria del producto |
| nombre | VARCHAR(150) | No | | Nombre del producto |
| precio | DECIMAL(10,2) | No | | Precio (>= 0) |
| fecha_reg | DATETIME | No | | Fecha de registro (por defecto GETDATE()) |
| estado | BIT | No | | 1 activo, 0 eliminado logico |

## Relaciones
- categoria (1) ---- (N) producto
