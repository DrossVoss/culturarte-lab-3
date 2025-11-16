/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package persistencia;

import java.io.Serializable;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Query;
import javax.persistence.EntityNotFoundException;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Root;
import logica.Colaboracion;
import logica.Pago;
import persistencia.exceptions.NonexistentEntityException;

/**
 *
 * @author Juanpi
 */
public class PagoJpaController implements Serializable {

    public PagoJpaController(EntityManagerFactory emf) {
        this.emf = emf;
    }
    private EntityManagerFactory emf = null;

    public EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    public void create(Pago pago) {
        EntityManager em = null;
        try {
            em = getEntityManager();
            em.getTransaction().begin();
            Colaboracion colaboracion = pago.getColaboracion();
            if (colaboracion != null) {
                colaboracion = em.getReference(colaboracion.getClass(), colaboracion.getId());
                pago.setColaboracion(colaboracion);
            }
            em.persist(pago);
            if (colaboracion != null) {
                Pago oldPagoOfColaboracion = colaboracion.getPago();
                if (oldPagoOfColaboracion != null) {
                    oldPagoOfColaboracion.setColaboracion(null);
                    oldPagoOfColaboracion = em.merge(oldPagoOfColaboracion);
                }
                colaboracion.setPago(pago);
                colaboracion = em.merge(colaboracion);
            }
            em.getTransaction().commit();
        } finally {
            if (em != null) {
                em.close();
            }
        }
    }

    public void edit(Pago pago) throws NonexistentEntityException, Exception {
        EntityManager em = null;
        try {
            em = getEntityManager();
            em.getTransaction().begin();
            Pago persistentPago = em.find(Pago.class, pago.getId());
            Colaboracion colaboracionOld = persistentPago.getColaboracion();
            Colaboracion colaboracionNew = pago.getColaboracion();
            if (colaboracionNew != null) {
                colaboracionNew = em.getReference(colaboracionNew.getClass(), colaboracionNew.getId());
                pago.setColaboracion(colaboracionNew);
            }
            pago = em.merge(pago);
            if (colaboracionOld != null && !colaboracionOld.equals(colaboracionNew)) {
                colaboracionOld.setPago(null);
                colaboracionOld = em.merge(colaboracionOld);
            }
            if (colaboracionNew != null && !colaboracionNew.equals(colaboracionOld)) {
                Pago oldPagoOfColaboracion = colaboracionNew.getPago();
                if (oldPagoOfColaboracion != null) {
                    oldPagoOfColaboracion.setColaboracion(null);
                    oldPagoOfColaboracion = em.merge(oldPagoOfColaboracion);
                }
                colaboracionNew.setPago(pago);
                colaboracionNew = em.merge(colaboracionNew);
            }
            em.getTransaction().commit();
        } catch (Exception ex) {
            String msg = ex.getLocalizedMessage();
            if (msg == null || msg.length() == 0) {
                int id = pago.getId();
                if (findPago(id) == null) {
                    throw new NonexistentEntityException("The pago with id " + id + " no longer exists.");
                }
            }
            throw ex;
        } finally {
            if (em != null) {
                em.close();
            }
        }
    }

    public void destroy(int id) throws NonexistentEntityException {
        EntityManager em = null;
        try {
            em = getEntityManager();
            em.getTransaction().begin();
            Pago pago;
            try {
                pago = em.getReference(Pago.class, id);
                pago.getId();
            } catch (EntityNotFoundException enfe) {
                throw new NonexistentEntityException("The pago with id " + id + " no longer exists.", enfe);
            }
            Colaboracion colaboracion = pago.getColaboracion();
            if (colaboracion != null) {
                colaboracion.setPago(null);
                colaboracion = em.merge(colaboracion);
            }
            em.remove(pago);
            em.getTransaction().commit();
        } finally {
            if (em != null) {
                em.close();
            }
        }
    }

    public List<Pago> findPagoEntities() {
        return findPagoEntities(true, -1, -1);
    }

    public List<Pago> findPagoEntities(int maxResults, int firstResult) {
        return findPagoEntities(false, maxResults, firstResult);
    }

    private List<Pago> findPagoEntities(boolean all, int maxResults, int firstResult) {
        EntityManager em = getEntityManager();
        try {
            CriteriaQuery cq = em.getCriteriaBuilder().createQuery();
            cq.select(cq.from(Pago.class));
            Query q = em.createQuery(cq);
            if (!all) {
                q.setMaxResults(maxResults);
                q.setFirstResult(firstResult);
            }
            return q.getResultList();
        } finally {
            em.close();
        }
    }

    public Pago findPago(int id) {
        EntityManager em = getEntityManager();
        try {
            return em.find(Pago.class, id);
        } finally {
            em.close();
        }
    }

    public int getPagoCount() {
        EntityManager em = getEntityManager();
        try {
            CriteriaQuery cq = em.getCriteriaBuilder().createQuery();
            Root<Pago> rt = cq.from(Pago.class);
            cq.select(em.getCriteriaBuilder().count(rt));
            Query q = em.createQuery(cq);
            return ((Long) q.getSingleResult()).intValue();
        } finally {
            em.close();
        }
    }
    
}
