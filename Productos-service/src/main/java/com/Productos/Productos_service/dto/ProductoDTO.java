package com.Productos.Productos_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.DecimalMax;
import lombok.Data;

import java.math.BigDecimal;

public class ProductoDTO {

    @Data
    public static class ProductoRequest {
        @NotBlank(message = "El nombre es requerido")
        private String nombre;

        @NotNull(message = "La categoría es requerida")
        private Long categoriaId;

        @NotNull(message = "El precio es requerido")
        @DecimalMin(value = "1000.0", inclusive = false, message = "El precio debe ser mayor que 1000 pesos")
        private BigDecimal precio;

        private String imagen;
        private String descripcion;

        @NotNull(message = "El stock es requerido")
        @Min(value = 1, message = "El stock debe ser al menos 1")
        @Max(value = 100, message = "El stock no puede superar 100")
        private Integer stock;

        @DecimalMax(value = "90.0", message = "El descuento no puede superar 90%")
        private BigDecimal descuento;
        private String tipo;
        private Integer activo;
    }

    @Data
    public static class StockUpdateRequest {
        @NotNull(message = "La cantidad a descontar es requerida")
        @Min(value = 1, message = "La cantidad a descontar debe ser al menos 1")
        private Integer cantidad;
    }

    @Data
    public static class CategoriaRequest {
        @NotBlank(message = "El nombre de la categoría es requerido")
        private String nombre;

        private Integer activo;
    }
}
