package cl.duoc.librovivo.controller;

import cl.duoc.librovivo.model.AudioLibro;
import cl.duoc.librovivo.model.Libro;
import cl.duoc.librovivo.model.Material;
import cl.duoc.librovivo.repository.MaterialRepository;
import cl.duoc.librovivo.repository.PersistenciaException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Controlador principal de la aplicación de escritorio LibroVivo.
 * Gestiona las validaciones del formulario, la tabla de materiales y los mensajes al usuario.
 */
public class MainController {

    public static final String TIPO_LIBRO = "Libro";
    public static final String TIPO_AUDIOLIBRO = "AudioLibro";

    private static final int ANIO_MINIMO = 1450;
    private static final int ANIO_MAXIMO = 2026;

    private static final DecimalFormat FORMATO_MONEDA;

    static {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.forLanguageTag("es-CL"));
        simbolos.setGroupingSeparator('.');
        FORMATO_MONEDA = new DecimalFormat("$#,##0", simbolos);
    }

    // Formulario común
    @FXML private ChoiceBox<String> tipoChoice;
    @FXML private TextField tituloText;
    @FXML private TextField anioText;
    @FXML private TextField copiasText;

    // Campos específicos de Libro
    @FXML private TextField autorText;
    @FXML private CheckBox estadoCheck;
    @FXML private CheckBox reservadoCheck;

    // Campo específico de AudioLibro
    @FXML private TextField duracionText;

    // Tabla de materiales
    @FXML private TableView<Material> materialesTableView;
    @FXML private TableColumn<Material, String> tipoColumn;
    @FXML private TableColumn<Material, String> tituloColumn;
    @FXML private TableColumn<Material, Integer> anioColumn;
    @FXML private TableColumn<Material, Integer> copiasColumn;
    @FXML private TableColumn<Material, String> costoColumn;

    // Área de mensajes
    @FXML private Label mensajeLabel;

    private final MaterialRepository repository = new MaterialRepository();
    private final ObservableList<Material> materiales = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        this.tipoChoice.getItems().addAll(TIPO_LIBRO, TIPO_AUDIOLIBRO);
        this.tipoChoice.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, nuevo) -> actualizarCamposPorTipo(nuevo)
        );
        actualizarCamposPorTipo(null);

        configurarTableView();
        cargarMaterialesIniciales();
    }

    private void configurarTableView() {
        this.materialesTableView.setItems(this.materiales);
        this.materialesTableView.setPlaceholder(new Label("No hay materiales registrados."));

        this.tipoColumn.setCellValueFactory(
                celda -> new ReadOnlyStringWrapper(celda.getValue().getTipo())
        );
        this.tituloColumn.setCellValueFactory(
                celda -> new ReadOnlyStringWrapper(celda.getValue().getTitulo())
        );
        this.anioColumn.setCellValueFactory(
                celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getAnioPublicacion())
        );
        this.copiasColumn.setCellValueFactory(
                celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getCopiasDisponibles())
        );
        this.costoColumn.setCellValueFactory(
                celda -> new ReadOnlyStringWrapper(
                        FORMATO_MONEDA.format(celda.getValue().calcularCostoPrestamo())
                )
        );
    }

    private void cargarMaterialesIniciales() {
        try {
            this.repository.cargar();
            this.materiales.setAll(this.repository.listar());
            mostrarInfo("Seleccione un tipo de material y complete los datos para registrar.");
        } catch (PersistenciaException e) {
            mostrarError("Error al leer los archivos de materiales.");
        }
    }

    private void actualizarCamposPorTipo(String tipo) {
        boolean esLibro = TIPO_LIBRO.equals(tipo);
        boolean esAudioLibro = TIPO_AUDIOLIBRO.equals(tipo);

        this.autorText.setDisable(!esLibro);
        this.estadoCheck.setDisable(!esLibro);
        this.reservadoCheck.setDisable(!esLibro);

        this.duracionText.setDisable(!esAudioLibro);
    }

    @FXML
    private void onRegistrar() {
        String tipo = this.tipoChoice.getValue();
        if (tipo == null) {
            mostrarError("Debe seleccionar un tipo de material (Libro o AudioLibro).");
            return;
        }

        String titulo = leerTexto(this.tituloText);
        if (titulo.isEmpty()) {
            mostrarError("El título no puede estar vacío ni contener solo espacios.");
            return;
        }

        String anioTexto = leerTexto(this.anioText);
        if (anioTexto.isEmpty()) {
            mostrarError("El año de publicación no puede estar vacío.");
            return;
        }
        int anio;
        try {
            anio = Integer.parseInt(anioTexto);
        } catch (NumberFormatException e) {
            mostrarError("El año de publicación debe ser un número entero válido.");
            return;
        }
        if (anio < ANIO_MINIMO || anio > ANIO_MAXIMO) {
            mostrarError("El año de publicación debe estar entre " + ANIO_MINIMO + " y " + ANIO_MAXIMO + ".");
            return;
        }

        String copiasTexto = leerTexto(this.copiasText);
        if (copiasTexto.isEmpty()) {
            mostrarError("Las copias disponibles no pueden estar vacías.");
            return;
        }
        int copias;
        try {
            copias = Integer.parseInt(copiasTexto);
        } catch (NumberFormatException e) {
            mostrarError("Las copias disponibles deben ser un número entero válido.");
            return;
        }
        if (copias <= 0) {
            mostrarError("Las copias disponibles deben ser mayores que cero.");
            return;
        }

        Material nuevoMaterial;
        try {
            if (TIPO_LIBRO.equals(tipo)) {
                String autor = leerTexto(this.autorText);
                if (autor.isEmpty()) {
                    mostrarError("El autor no puede estar vacío ni contener solo espacios.");
                    return;
                }
                boolean buenEstado = this.estadoCheck.isSelected();
                boolean reservado = this.reservadoCheck.isSelected();

                Libro libro = new Libro(titulo, anio, copias, autor, buenEstado);
                if (reservado) {
                    libro.reservar();
                }
                nuevoMaterial = libro;
            } else if (TIPO_AUDIOLIBRO.equals(tipo)) {
                String duracionTexto = leerTexto(this.duracionText);
                if (duracionTexto.isEmpty()) {
                    mostrarError("La duración en minutos no puede estar vacía.");
                    return;
                }
                int duracion;
                try {
                    duracion = Integer.parseInt(duracionTexto);
                } catch (NumberFormatException e) {
                    mostrarError("La duración debe ser un número entero válido en minutos.");
                    return;
                }
                if (duracion <= 0) {
                    mostrarError("La duración debe ser un número de minutos mayor que cero.");
                    return;
                }
                nuevoMaterial = new AudioLibro(titulo, anio, copias, duracion);
            } else {
                mostrarError("Debe seleccionar un tipo de material válido.");
                return;
            }
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
            return;
        }

        try {
            this.repository.registrar(nuevoMaterial);
            this.materiales.add(nuevoMaterial);
            mostrarExito(nuevoMaterial.getTitulo() + " (" + nuevoMaterial.getTipo() + ") registrado correctamente.");
            limpiarFormulario();
        } catch (PersistenciaException e) {
            mostrarError("Error al guardar el material en los archivos.");
        }
    }

    @FXML
    private void onEliminar() {
        Material seleccionado = this.materialesTableView.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Debe seleccionar un material de la tabla para eliminar.");
            return;
        }

        try {
            boolean eliminado = this.repository.eliminar(seleccionado);
            if (eliminado) {
                this.materiales.remove(seleccionado);
                mostrarExito(seleccionado.getTitulo() + " (" + seleccionado.getTipo() + ") eliminado correctamente.");
            } else {
                mostrarError("No se encontró el material seleccionado en el registro.");
            }
        } catch (PersistenciaException e) {
            mostrarError("Error al guardar los cambios en los archivos al eliminar.");
        }
    }

    private void limpiarFormulario() {
        this.tipoChoice.getSelectionModel().clearSelection();
        this.tituloText.clear();
        this.anioText.clear();
        this.copiasText.clear();
        this.autorText.clear();
        this.estadoCheck.setSelected(false);
        this.reservadoCheck.setSelected(false);
        this.duracionText.clear();
    }

    private static String leerTexto(TextField campo) {
        String valor = campo.getText();
        return valor == null ? "" : valor.trim();
    }

    private void mostrarExito(String mensaje) {
        this.mensajeLabel.setStyle("-fx-text-fill: #1a7f37; -fx-font-weight: bold;");
        this.mensajeLabel.setText(mensaje);
    }

    private void mostrarError(String mensaje) {
        this.mensajeLabel.setStyle("-fx-text-fill: #cf222e; -fx-font-weight: bold;");
        this.mensajeLabel.setText(mensaje);
    }

    private void mostrarInfo(String mensaje) {
        this.mensajeLabel.setStyle("-fx-text-fill: #334155;");
        this.mensajeLabel.setText(mensaje);
    }
}
