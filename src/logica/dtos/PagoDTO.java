package logica.dtos;

import java.io.Serializable;
import java.util.Date;
import logica.Pago;

public class PagoDTO implements Serializable {

    private int id;
    private float monto;
    private String metodo;     // Tarjeta / Transferencia / PayPal
    private String detalle;    // info específica (banco, tipo tarjeta, etc.)
    private String titular;
    private Date fecha;

    // ----- Constructores -----
    public PagoDTO() {}

    public PagoDTO(int id, float monto, String metodo, String detalle, String titular, Date fecha) {
        this.id = id;
        this.monto = monto;
        this.metodo = metodo;
        this.detalle = detalle;
        this.titular = titular;
        this.fecha = fecha;
    }

    // ----- Getters y Setters -----
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public float getMonto() {
        return monto;
    }

    public void setMonto(float monto) {
        this.monto = monto;
    }

    public String getMetodo() {
        return metodo;
    }

    public void setMetodo(String metodo) {
        this.metodo = metodo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public String getTitular() {
        return titular;
    }

    public void setTitular(String titular) {
        this.titular = titular;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    // ----- Conversión desde entidad -----
    public static PagoDTO fromEntity(Pago p) {
        if (p == null) return null;

        return new PagoDTO(
            p.getId(),
            p.getMonto(),
            p.getMetodo(),
            p.getDetalle(),
            p.getTitular(),
            p.getFecha()
        );
    }

    @Override
    public String toString() {
        return "PagoDTO{" +
                "id=" + id +
                ", monto=" + monto +
                ", metodo='" + metodo + '\'' +
                ", titular='" + titular + '\'' +
                ", fecha=" + fecha +
                '}';
    }
}
