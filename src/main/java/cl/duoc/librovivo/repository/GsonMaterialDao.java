package cl.duoc.librovivo.repository;

import cl.duoc.librovivo.model.Material;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GsonMaterialDao<T extends Material> implements MaterialDao<T> {
    private final Path archivo;
    private final Type tipoLista;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public GsonMaterialDao(String archivo, Class<T> clase) {
        this.archivo = Path.of(archivo);
        this.tipoLista = TypeToken.getParameterized(List.class, clase).getType();
    }

    @Override
    public List<T> leer() {
        if (Files.notExists(this.archivo)) {
            return new ArrayList<>();
        }
        try (Reader lector = Files.newBufferedReader(this.archivo, StandardCharsets.UTF_8)) {
            List<T> materiales = this.gson.fromJson(lector, this.tipoLista);
            if (materiales == null) {
                return new ArrayList<>();
            }
            List<T> validos = new ArrayList<>();
            for (T material : materiales) {
                if (material != null && material.getTitulo() != null && !material.getTitulo().trim().isEmpty()) {
                    validos.add(material);
                }
            }
            return validos;
        } catch (IOException | JsonParseException e) {
            throw new PersistenciaException(PersistenciaException.ALERTA_LECTURA, e);
        }
    }

    @Override
    public void guardar(List<T> materiales) {
        try(Writer escritor = Files.newBufferedWriter(this.archivo,StandardCharsets.UTF_8)){
            this.gson.toJson(materiales,this.tipoLista, escritor);
        }catch (IOException | JsonParseException e){
            throw new PersistenciaException(PersistenciaException.ALERTA_ESCRITURA,e);
        }
    }
}
