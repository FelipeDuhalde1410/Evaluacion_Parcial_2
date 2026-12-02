package cl.duoc.librovivo.repository;

import cl.duoc.librovivo.model.Material;
import cl.duoc.librovivo.model.Libro;
import cl.duoc.librovivo.model.AudioLibro;

import java.util.ArrayList;
import java.util.List;

public class MaterialRepository {
    public static final String ARCHIVO_LIBROS = "libros.json";
    public static final String ARCHIVO_AUDIOLIBROS = "audiolibros.json";

    private final MaterialDao<Libro> librosDao;
    private final MaterialDao<AudioLibro> audioLibrosDao;
    private final List<Libro> libros = new ArrayList<>();
    private final List<AudioLibro> audioLibros = new ArrayList<>();

    public MaterialRepository(){
        this(new GsonMaterialDao<>(ARCHIVO_LIBROS, Libro.class),new GsonMaterialDao<>(ARCHIVO_AUDIOLIBROS, AudioLibro.class));
    }

    public MaterialRepository(MaterialDao<Libro> librosDao, MaterialDao<AudioLibro> audioLibrosDao){
        this.librosDao = librosDao;
        this.audioLibrosDao = audioLibrosDao;
    }

    public void cargar(){
        List<Libro> leidosLibros = this.librosDao.leer();
        List<AudioLibro> leidosAudioLibros = this.audioLibrosDao.leer();
        this.libros.clear();
        this.libros.addAll(leidosLibros);
        this.audioLibros.clear();
        this.audioLibros.addAll(leidosAudioLibros);
    }

    public List<Material> listar(){
        List<Material> todos = new ArrayList<>(this.libros);
        todos.addAll(this.audioLibros);

        return todos;
    }

    public void registrar(Material material){
        if(material instanceof Libro libro){
            this.libros.add(libro);
            try{
                librosDao.guardar(this.libros);
            }catch(PersistenciaException e){
                this.libros.remove(libros.size()-1);
                throw e;
            }
        } else if (material instanceof AudioLibro audioLibro) {
            this.audioLibros.add(audioLibro);
            try{
                audioLibrosDao.guardar(this.audioLibros);
            }catch(PersistenciaException e){
                this.audioLibros.remove(audioLibros.size()-1);
                throw e;
            }

        }else{
            throw new IllegalArgumentException("Tipo de material no soportado");
        }
    }

    public boolean eliminar(Material material){
        if(material instanceof Libro){
            return this.eliminarDe(libros,librosDao,material);
        } else if (material instanceof AudioLibro) {
            return this.eliminarDe(audioLibros,audioLibrosDao,material);
        }
        return false;
    }

    private <T extends Material> boolean eliminarDe(List<T> lista,MaterialDao<T> dao,Material material){
        int posicion = indiceDe(lista, material);
        if(posicion < 0){
            return false;
        }
        T eliminado = lista.remove(posicion);
        try{
            dao.guardar(lista);
        }catch (PersistenciaException e){
            lista.add(posicion, eliminado);
            throw e;
        }
        return true;
    }

    private static int indiceDe(List<? extends Material> lista, Material material){
        for(int i = 0; i < lista.size(); i++){
            if(lista.get(i) == material){
                return i;
            }
        }
        return -1;
    }

}
