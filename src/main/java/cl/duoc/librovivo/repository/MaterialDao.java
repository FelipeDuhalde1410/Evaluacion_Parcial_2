package cl.duoc.librovivo.repository;

import cl.duoc.librovivo.model.Material;
import java.util.List;

public interface MaterialDao<T extends Material> {
    List<T> leer();
    void guardar(List<T> materiales);
}
