/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package logica;

/**
 *
 * @author Juanpi
 */
import java.io.Serializable;
import java.time.LocalDate;
import java.time.ZoneId;

import java.util.Date;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import javax.persistence.Entity;
import javax.persistence.Basic;
import javax.persistence.CascadeType;
import javax.persistence.Id;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;

import javax.persistence.ManyToOne;
import javax.persistence.JoinColumn;
import javax.persistence.OneToOne;

@Entity
public class Colaboracion implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    int id;
    @ManyToOne
    @JoinColumn(name = "colaborador_id")
    private Colaborador colaborador;
    @ManyToOne
    @JoinColumn(name = "propuesta_titulo")
    private Propuesta propuesta;
    @Basic
    private float montoAportado;
    @Temporal(TemporalType.DATE)
    private Date fecha;
    @Basic
    private String tipoRetorno; //entrada o porcentaje o ambas

    @OneToOne(mappedBy = "colaboracion", cascade = CascadeType.ALL)
    private Pago pago;

    @Basic
    private boolean pagada;

    public Colaboracion() {

    }

    public Colaboracion(Colaborador colab, Propuesta prop, float montoAportado, String tipoRetorno) {
        this.colaborador = colab;
        this.propuesta = prop;
        this.montoAportado = montoAportado;
        this.tipoRetorno = tipoRetorno;
        this.fecha = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()); //
    }

    public int getId() {
        return this.id;
    }

    public Propuesta getPropuesta() {
        return propuesta;
    }

    public Colaborador getColaborador() {
        return colaborador;
    }

    public Float getMontoAportado() {
        return montoAportado;
    }

    public String getTipoRetorno() {
        return tipoRetorno;
    }

    public Date getFecha() {
        return fecha;
    }

    //para los test.
    public void setId(int id) {
        this.id = id;
    }

    public Pago getPago() {
        return pago;
    }

    public void setPago(Pago pago) {
        this.pago = pago;
    }

    public boolean estaPagada() {
        return this.pago != null;
    }

    public boolean isPagada() {
        return pagada;
    }

    public void setPagada(boolean pagada) {
        this.pagada = pagada;
    }

}
