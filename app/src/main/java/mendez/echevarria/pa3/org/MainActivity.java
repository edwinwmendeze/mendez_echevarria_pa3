package mendez.echevarria.pa3.org;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MENDEZ_PA3";

    // Componentes de la interfz
    private TextInputEditText editTextNombre, editTextCorreo, editTextMensaje;
    private Button buttonGuardar, buttonMostrar;
    private TextView textViewDatos;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inicializamos Firestore
        db = FirebaseFirestore.getInstance();

        // Vinculamos componentes con el XML
        inicializarVistas();

        // Configuramos eventos de botones
        configurarListeners();

        // Mostramos datos al iniciar
        mostrarDatos();
    }

    /**
     * Vinculamos los componentes del XML con variables Java
     */
    private void inicializarVistas() {
        editTextNombre = findViewById(R.id.editTextNombre);
        editTextCorreo = findViewById(R.id.editTextCorreo);
        editTextMensaje = findViewById(R.id.editTextMensaje);
        buttonGuardar = findViewById(R.id.buttonGuardar);
        buttonMostrar = findViewById(R.id.buttonMostrar);
        textViewDatos = findViewById(R.id.textViewDatos);
    }

    /**
     * Configuramos los eventos de clic de los botones
     */
    private void configurarListeners() {
        buttonGuardar.setOnClickListener(v -> guardarDatos());
        buttonMostrar.setOnClickListener(v -> mostrarDatos());
    }

    /**
     * Guardamos los datos del formulario en Firebase - Firestore
     */
    private void guardarDatos() {
        // Obtenemos valores de los campos
        String nombre = editTextNombre.getText().toString().trim();
        String correo = editTextCorreo.getText().toString().trim();
        String mensaje = editTextMensaje.getText().toString().trim();

        // Validamos que los campos no esten vacios
        if (nombre.isEmpty()) {
            editTextNombre.setError("El nombre es obligatorio");
            editTextNombre.requestFocus();
            return;
        }

        if (correo.isEmpty()) {
            editTextCorreo.setError("El correo es obligatorio");
            editTextCorreo.requestFocus();
            return;
        }

        // Validamos el formato de correo electronico
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            editTextCorreo.setError("Ingresa un correo válido");
            editTextCorreo.requestFocus();
            return;
        }

        if (mensaje.isEmpty()) {
            editTextMensaje.setError("El mensaje es obligatorio");
            editTextMensaje.requestFocus();
            return;
        }

        // Creamos el documento con los datos
        Map<String, Object> contacto = new HashMap<>();
        contacto.put("nombre", nombre);
        contacto.put("correo", correo);
        contacto.put("mensaje", mensaje);
        contacto.put("fecha", obtenerFechaActual());

        // Guardamos en Firestore
        db.collection("contactos")
                .add(contacto)
                .addOnSuccessListener(documentReference -> {
                    // Guardado exitosamente
                    String idGenerado = documentReference.getId();
                    Toast.makeText(MainActivity.this,
                            "Datos guardados exitosamente\nID: " + idGenerado.substring(0, 6) + "...",
                            Toast.LENGTH_LONG).show();

                    Log.d(TAG, "Documento guardado con ID: " + idGenerado);

                    // Limpiamos campos
                    limpiarCampos();

                    // Actualizamos lista automáticamente (igual que mostrar jeje)
                    mostrarDatos();
                })
                .addOnFailureListener(e -> {
                    // Error al guardar
                    Toast.makeText(MainActivity.this,
                            "Error al guardar: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    Log.e(TAG, "Error al guardar documento", e);
                });
    }

    /**
     * Obtenemos y mostramos todos los registros de Firebase-Firestore
     */
    private void mostrarDatos() {
        // Mostramos mensaje de carga
        textViewDatos.setText("Cargando datos...");

        // Consultamos la colección "contactos"
        db.collection("contactos")
                .orderBy("fecha", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        StringBuilder listaDatos = new StringBuilder();
                        int contador = 0;

                        // Iteramos sobre cada documento
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            contador++;

                            // Obtenemos datos del documento
                            String id = document.getId();
                            String nombre = document.getString("nombre");
                            String correo = document.getString("correo");
                            String mensaje = document.getString("mensaje");
                            String fecha = document.getString("fecha");

                            // Formateamos y agregamos a la  salida
                            listaDatos.append("Registro #").append(contador).append("\n");
                            listaDatos.append("ID: ").append(id.substring(0, 8)).append("...\n");
                            listaDatos.append("Nombre: ").append(nombre).append("\n");
                            listaDatos.append("Correo: ").append(correo).append("\n");
                            listaDatos.append("Mensaje: ").append(mensaje).append("\n");
                            listaDatos.append("Fecha: ").append(fecha).append("\n");
                            listaDatos.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                        }

                        // Mostramos resultados o mensaje si no hay datos
                        if (contador == 0) {
                            textViewDatos.setText("📭 No hay registros guardados aún.\n\nPresiona GUARDAR para añadir el primero.");
                        } else {
                            textViewDatos.setText("Total de registros: " + contador + "\n\n" + listaDatos.toString());
                        }

                        Log.d(TAG, "Documentos recuperados: " + contador);
                    } else {
                        // Error al leer datos
                        textViewDatos.setText("Error al cargar datos.\nIntenta nuevamente mi KING.");
                        Log.e(TAG, "Error al obtener documentos", task.getException());
                        Toast.makeText(MainActivity.this,
                                "Error al cargar datos",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Limpia todos los campos del formulario
     */
    private void limpiarCampos() {
        editTextNombre.setText("");
        editTextCorreo.setText("");
        editTextMensaje.setText("");
        editTextNombre.requestFocus();
    }

    /**
     * Obtiene la fecha y hora actual en formato legible
     * @return String con la fecha formateada
     */
    private String obtenerFechaActual() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date());
    }
}