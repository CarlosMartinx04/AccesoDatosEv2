package org.example;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.type.ModeEnum;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.Date;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static Scanner sc = new Scanner(System.in);
    public static void main(String[] args) throws JRException {

        String jdbcPath = "jdbc:sqlite:src\\main\\resources\\usuarios.db";

        System.out.println("Estableciendo conexión.");

        try (Connection connection = DriverManager.getConnection(jdbcPath)){
            //1. Conectando a la base de datos embebida mediante JDBC
            System.out.println("Conexión establecida.");

            String createTable = """
                    CREATE TABLE IF NOT EXISTS usuarios(
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        nombre TEXT,
                        contraseña TEXT,
                        rol TEXT,
                        ultimo_acceso TEXT
                    );
                    """;

            connection.createStatement().execute(createTable);

            menu(connection);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void menu(Connection connection) throws SQLException, JRException {
        int opcion = 0;
        while(opcion!=5){
            System.out.println("============MENU============");
            System.out.println("Insertar usuarios(1)\nListar usuarios(2)\nGenerar informes(3)\nIniciar sesión(4)\nSalir(5)\nOpción: ");
            opcion = sc.nextInt();

            switch (opcion){
                case 1 -> insertarUsuario(connection);
                case 2 -> listarUsuarios(connection);
                case 3 -> generarInforme(connection);
                case 4 -> iniciarSesion(connection);
                case 5 -> System.out.println("Cerrando menu...");
                default -> {
                    System.out.println("Escribe un número correcto: 1, 2, 3, 4, 5");
                }
            }
        }
    }

    public static void insertarUsuario(Connection connection) throws SQLException {
        System.out.println("============Insertar Usuario============");
        System.out.print("Nombre del usuaurio: ");
        String nombre = sc.next();

        System.out.print("Contraseña del usuaurio: ");
        String contraseña = BCrypt.hashpw(sc.next(), BCrypt.gensalt(10));

        System.out.print("rol del usuaurio: ");
        String rol = sc.next();

        System.out.print("Nombre del usuaurio: ");
        String ultimoAcceso = null;

        String queryCreateUser = """
                INSERT INTO usuarios(nombre,contraseña,rol,ultimo_acceso) VALUES (?,?,?,?);
                """;

        PreparedStatement ps = connection.prepareStatement(queryCreateUser);
        ps.setString(1, nombre);
        ps.setString(2, contraseña);
        ps.setString(3, rol);
        ps.setString(4, ultimoAcceso);

        ps.executeUpdate();

    }

    public static void listarUsuarios(Connection connection) throws SQLException {
        System.out.println("============Listar Usuarios============");
        String queryList = """
                SELECT * FROM usuarios;
                """;
        Statement statement = connection.createStatement();
        ResultSet resultSet = statement.executeQuery(queryList);

        while(resultSet.next()){
            System.out.println("Nombre: "+resultSet.getString("nombre")+
                    "; Rol: "+resultSet.getString("rol")+
                    "; Último acceso: "+resultSet.getString("ultimo_acceso"));
        }
        resultSet.close();
        statement.close();
    }

    public static void generarInforme(Connection connection) throws JRException, SQLException {
        System.out.println("============Generar Informe============");
        System.out.println("Generando el informe...");

        String templatePath = "C:\\Users\\carlo\\IdeaProjects\\AccesoDatosEv2\\src\\main\\resources\\template.jrxml";

        //2. Compilar la plantilla.
        JasperReport report = JasperCompileManager.compileReport(templatePath);

        //3. Crear parametros para la plantilla template.jrxml
        HashMap<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", "Informe de Usuarios");

        ResultSet resultSet = connection.prepareStatement("SELECT * FROM usuarios").executeQuery();
        JRResultSetDataSource jrResultSetDataSource = new JRResultSetDataSource(resultSet);

        JasperPrint jasperPrint = JasperFillManager.fillReport(report, parameters, jrResultSetDataSource);

        JasperExportManager.exportReportToPdfFile(jasperPrint, "informe.pdf");
    }

    public static void iniciarSesion(Connection connection) throws SQLException {
        System.out.println("Escribe el nombre del usuario: ");
        String nombre = sc.next();
        PreparedStatement ps = connection.prepareStatement("SELECT * FROM usuarios WHERE nombre =?");
        ps.setString(1, nombre);
        ResultSet resultSet = ps.executeQuery();

        if(resultSet.next()){
            System.out.print("Introduce tu contraseña:");
            String contraseña = sc.next();
            if(BCrypt.checkpw(contraseña, resultSet.getString("contraseña"))){
                System.out.println("Sesion Iniciada.");
                try(PreparedStatement preparedStatement = connection.prepareStatement("UPDATE usuarios SET ultimo_acceso=? WHERE id=?")){
                    LocalDate fecha = LocalDate.now();
                    preparedStatement.setString(1, String.valueOf(fecha));
                    preparedStatement.setInt(2, resultSet.getInt("id"));
                    preparedStatement.executeUpdate();
                }catch (SQLException e){
                    System.out.println("Error al actualizar");
                }

                System.out.println("Usuario actualizado.");

            } else {
                System.out.println("Contraseña incorrecta");
            }
        }


        resultSet.close();
    }


}
