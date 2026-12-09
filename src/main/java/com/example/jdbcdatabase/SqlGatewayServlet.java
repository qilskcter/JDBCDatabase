package com.example.jdbcdatabase;

import java.io.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import com.example.jdbcdatabase.sql.SQLUtil;

@WebServlet("/sqlGateway")
public class SqlGatewayServlet extends HttpServlet {

    private String getDbUrl() {
        String url = System.getenv("DB_URL");
        return (url != null && !url.isBlank()) ? url : "jdbc:postgresql://localhost:5432/murach";
    }

    private String getDbUser() {
        String user = System.getenv("DB_USER");
        return (user != null && !user.isBlank()) ? user : "postgres";
    }

    private String getDbPassword() {
        String password = System.getenv("DB_PASSWORD");
        return (password != null && !password.isBlank()) ? password : "123456";
    }

    @Override
    public void init() throws ServletException {
        try {
            Class.forName("org.postgresql.Driver");
            try (Connection connection = DriverManager.getConnection(getDbUrl(), getDbUser(), getDbPassword());
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS users ("
                        + "userid SERIAL PRIMARY KEY, "
                        + "email VARCHAR(100) NOT NULL UNIQUE, "
                        + "firstname VARCHAR(50) NOT NULL, "
                        + "lastname VARCHAR(50) NOT NULL)");
                try (ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM users")) {
                    if (rs.next() && rs.getInt(1) == 0) {
                        statement.executeUpdate(
                                "INSERT INTO users (email, firstname, lastname) VALUES "
                                + "('jsmith@gmail.com', 'John', 'Smith'), "
                                + "('andi@murach.com', 'Andrea', 'Steelman'), "
                                + "('joelmurach@yahoo.com', 'Joel', 'Murach')");
                    }
                }
            }
        } catch (Exception e) {
            log("Database initialization skipped or failed: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String sqlStatement = request.getParameter("sqlStatement");
        String sqlResult = "";
        try {
            Class.forName("org.postgresql.Driver");

            try (Connection connection = DriverManager.getConnection(
                    getDbUrl(), getDbUser(), getDbPassword());
                 Statement statement = connection.createStatement()) {

                if (sqlStatement != null) {
                    sqlStatement = sqlStatement.trim();
                    if (sqlStatement.length() >= 6) {
                        String sqlType = sqlStatement.substring(0, 6);

                        if (sqlType.equalsIgnoreCase("select")) {
                            try (ResultSet resultSet = statement.executeQuery(sqlStatement)) {
                                sqlResult = SQLUtil.getHtmlTable(resultSet);
                            }
                        } else {
                            int i = statement.executeUpdate(sqlStatement);
                            if (i == 0) {
                                sqlResult =
                                        "<p>The statement executed successfully.</p>";
                            } else {
                                sqlResult =
                                        "<p>The statement executed successfully.<br>"
                                        + i + " row(s) affected.</p>";
                            }
                        }
                    }
                }
            }
        } catch (ClassNotFoundException e) {
            sqlResult = "<p>Error loading the database driver: <br>"
                    + e.getMessage() + "</p>";
        } catch (SQLException e) {
            sqlResult = "<p>Error executing the SQL statement: <br>"
                    + e.getMessage() + "</p>";
        }

        HttpSession session = request.getSession();
        session.setAttribute("sqlResult", sqlResult);
        session.setAttribute("sqlStatement", sqlStatement);

        String url = "/index.jsp";
        getServletContext()
                .getRequestDispatcher(url)
                .forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {
        getServletContext()
                .getRequestDispatcher("/index.jsp")
                .forward(request, response);
    }
}
