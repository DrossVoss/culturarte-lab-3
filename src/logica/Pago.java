package logica;

import java.io.Serializable;
import java.util.Date;
import javax.persistence.*;

@Entity
public class Pago implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Temporal(TemporalType.TIMESTAMP)
    private Date fecha;

    private float monto;

    private String metodo; // Tarjeta / Transferencia / PayPal
    private String detalle; // info de tarjeta o cuenta
    private String titular;

    @OneToOne
    @JoinColumn(name = "colaboracion_id")
    private Colaboracion colaboracion;

    public Pago() {}

    public Pago(float monto, String metodo, String detalle, String titular, Colaboracion colaboracion) {
        this.fecha = new Date();
        this.monto = monto;
        this.metodo = metodo;
        this.detalle = detalle;
        this.titular = titular;
        this.colaboracion = colaboracion;
    }

    // Getters y setters
    public int getId() { return id; }
    public Date getFecha() { return fecha; }
    public float getMonto() { return monto; }
    public String getMetodo() { return metodo; }
    public String getDetalle() { return detalle; }
    public String getTitular() { return titular; }
    public Colaboracion getColaboracion() { return colaboracion; }

    public void setColaboracion(Colaboracion c) { this.colaboracion = c; }
}
