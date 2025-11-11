package com.example.socialnetwork;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.neo4j.driver.Values;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class MiniSocialNetwork {
    private final Driver driver;
    private static final String CUSTOM_PROP = "profesion";

    public MiniSocialNetwork(String uri, String user, String password) {
        driver = GraphDatabase.driver(uri, AuthTokens.basic(user, password));
        try (Session session = driver.session()) {
            try {
                session.executeWrite(tx -> tx.run("CREATE CONSTRAINT persona_nombre_unique IF NOT EXISTS FOR (p:Persona) REQUIRE p.nombre IS UNIQUE"));
            } catch (Exception ignored) {
            }
        }
    }

    public void close() {
        driver.close();
    }

    public boolean addPerson(String nombre, String ciudad, String profesion) {
        try (Session session = driver.session()) {
            return session.executeWrite(tx -> {
                Result r = tx.run("MATCH (p:Persona {nombre: $nombre}) RETURN p", Values.parameters("nombre", nombre));
                if (r.hasNext()) return false;
                tx.run("CREATE (p:Persona {nombre: $nombre, ciudad: $ciudad, profesion: $profesion})",
                        Values.parameters("nombre", nombre, "ciudad", ciudad, "profesion", profesion));
                return true;
            });
        }
    }

    public List<String> listAllPeople() {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<String> out = new ArrayList<>();
                Result r = tx.run("MATCH (p:Persona) RETURN p.nombre AS nombre, p.ciudad AS ciudad, p.profesion AS profesion ORDER BY p.nombre");
                while (r.hasNext()) {
                    Record rec = r.next();
                    out.add(String.format("%s | %s | %s", rec.get("nombre").asString(), rec.get("ciudad").asString(), rec.get("profesion").asString()));
                }
                return out;
            });
        }
    }

    public String searchPerson(String nombre) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                Result r = tx.run("MATCH (p:Persona {nombre: $nombre}) RETURN p.nombre AS nombre, p.ciudad AS ciudad, p.profesion AS profesion", Values.parameters("nombre", nombre));
                if (!r.hasNext()) return null;
                Record rec = r.next();
                return String.format("%s | %s | %s", rec.get("nombre").asString(), rec.get("ciudad").asString(), rec.get("profesion").asString());
            });
        }
    }

    public boolean deletePerson(String nombre) {
        try (Session session = driver.session()) {
            return session.executeWrite(tx -> {
                Result r = tx.run("MATCH (p:Persona {nombre: $nombre}) RETURN p", Values.parameters("nombre", nombre));
                if (!r.hasNext()) return false;
                tx.run("MATCH (p:Persona {nombre: $nombre}) DETACH DELETE p", Values.parameters("nombre", nombre));
                return true;
            });
        }
    }

    public boolean createFriendship(String nameA, String nameB) {
        if (nameA.equals(nameB)) return false;
        try (Session session = driver.session()) {
            return session.executeWrite(tx -> {
                Result ra = tx.run("MATCH (a:Persona {nombre: $nameA}) RETURN a", Values.parameters("nameA", nameA));
                Result rb = tx.run("MATCH (b:Persona {nombre: $nameB}) RETURN b", Values.parameters("nameB", nameB));
                if (!ra.hasNext() || !rb.hasNext()) return false;
                Result rf = tx.run("MATCH (a:Persona {nombre: $nameA})-[r:AMIGO_DE]-(b:Persona {nombre: $nameB}) RETURN r", Values.parameters("nameA", nameA, "nameB", nameB));
                if (rf.hasNext()) return false;
                tx.run("MATCH (a:Persona {nombre: $nameA}), (b:Persona {nombre: $nameB}) CREATE (a)-[:AMIGO_DE]->(b)", Values.parameters("nameA", nameA, "nameB", nameB));
                return true;
            });
        }
    }

    public List<String> getFriends(String nombre) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<String> out = new ArrayList<>();
                Result r = tx.run("MATCH (p:Persona {nombre: $nombre})-[:AMIGO_DE]-(f:Persona) RETURN DISTINCT f.nombre AS nombre", Values.parameters("nombre", nombre));
                while (r.hasNext()) out.add(r.next().get("nombre").asString());
                return out;
            });
        }
    }

    public boolean deleteFriendship(String nameA, String nameB) {
        try (Session session = driver.session()) {
            return session.executeWrite(tx -> {
                Result r = tx.run("MATCH (a:Persona {nombre: $nameA})-[rel:AMIGO_DE]-(b:Persona {nombre: $nameB}) RETURN rel", Values.parameters("nameA", nameA, "nameB", nameB));
                if (!r.hasNext()) return false;
                tx.run("MATCH (a:Persona {nombre: $nameA})-[rel:AMIGO_DE]-(b:Persona {nombre: $nameB}) DELETE rel", Values.parameters("nameA", nameA, "nameB", nameB));
                return true;
            });
        }
    }

    public List<String> recommendByCity(String nombre) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<String> out = new ArrayList<>();
                Result r = tx.run("MATCH (p:Persona {nombre: $nombre}) MATCH (cand:Persona {ciudad: p.ciudad}) WHERE cand.nombre <> p.nombre AND NOT (p)-[:AMIGO_DE]-(cand) RETURN cand.nombre AS nombre ORDER BY cand.nombre", Values.parameters("nombre", nombre));
                while (r.hasNext()) out.add(r.next().get("nombre").asString());
                return out;
            });
        }
    }

    public List<String> recommendByProfession(String nombre) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<String> out = new ArrayList<>();
                Result r = tx.run("MATCH (p:Persona {nombre: $nombre}) MATCH (cand:Persona) WHERE cand." + CUSTOM_PROP + " = p." + CUSTOM_PROP + " AND cand.nombre <> p.nombre AND NOT (p)-[:AMIGO_DE]-(cand) RETURN cand.nombre AS nombre ORDER BY cand.nombre", Values.parameters("nombre", nombre));
                while (r.hasNext()) out.add(r.next().get("nombre").asString());
                return out;
            });
        }
    }

    public int totalPeople() {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run("MATCH (p:Persona) RETURN count(p) AS c").single().get("c").asInt());
        }
    }

    public int totalFriendships() {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run("MATCH (a:Persona)-[r:AMIGO_DE]->(b:Persona) RETURN count(r) AS c").single().get("c").asInt());
        }
    }

    private static void printMenu() {
        System.out.println("=== Mini Social Network ===");
        System.out.println("1. Add person");
        System.out.println("2. List all people");
        System.out.println("3. Search person");
        System.out.println("4. Create friendship");
        System.out.println("5. View friends of a person");
        System.out.println("6. Delete friendship");
        System.out.println("7. City-based recommendations");
        System.out.println("8. Recommendations by profesion");
        System.out.println("9. Statistics");
        System.out.println("0. Exit");
        System.out.print("Select option: ");
    }

    public static void main(String[] args) {
        String uri = System.getenv().getOrDefault("NEO4J_URI", "bolt://localhost:7687");
        String user = System.getenv().getOrDefault("NEO4J_USER", "neo4j");
        String pass = System.getenv().getOrDefault("NEO4J_PASSWORD", "password123");

        MiniSocialNetwork app = new MiniSocialNetwork(uri, user, pass);
        Scanner sc = new Scanner(System.in);
        try {
            while (true) {
                printMenu();
                String opt = sc.nextLine().trim();
                switch (opt) {
                    case "1":
                        System.out.print("Nombre: ");
                        String nombre = sc.nextLine().trim();
                        System.out.print("Ciudad: ");
                        String ciudad = sc.nextLine().trim();
                        System.out.print("profesion: ");
                        String prof = sc.nextLine().trim();
                        boolean added = app.addPerson(nombre, ciudad, prof);
                        if (added) System.out.println("Persona agregada.");
                        else System.out.println("Ya existe una persona con ese nombre.");
                        break;
                    case "2":
                        List<String> people = app.listAllPeople();
                        if (people.isEmpty()) System.out.println("No hay personas registradas.");
                        else people.forEach(System.out::println);
                        break;
                    case "3":
                        System.out.print("Buscar nombre: ");
                        String qn = sc.nextLine().trim();
                        String res = app.searchPerson(qn);
                        if (res == null) System.out.println("Persona no encontrada.");
                        else System.out.println(res);
                        break;
                    case "4":
                        System.out.print("Nombre A: ");
                        String a = sc.nextLine().trim();
                        System.out.print("Nombre B: ");
                        String b = sc.nextLine().trim();
                        boolean cf = app.createFriendship(a, b);
                        if (cf) System.out.println("Amistad creada.");
                        else System.out.println("No se pudo crear la amistad (revisar nombres o ya existe).");
                        break;
                    case "5":
                        System.out.print("Nombre: ");
                        String nf = sc.nextLine().trim();
                        List<String> friends = app.getFriends(nf);
                        if (friends.isEmpty()) System.out.println("No tiene amigos o la persona no existe.");
                        else friends.forEach(System.out::println);
                        break;
                    case "6":
                        System.out.print("Nombre A: ");
                        String da = sc.nextLine().trim();
                        System.out.print("Nombre B: ");
                        String db = sc.nextLine().trim();
                        boolean del = app.deleteFriendship(da, db);
                        if (del) System.out.println("Amistad eliminada.");
                        else System.out.println("No se encontró la amistad.");
                        break;
                    case "7":
                        System.out.print("Nombre: ");
                        String rc = sc.nextLine().trim();
                        List<String> recs = app.recommendByCity(rc);
                        if (recs.isEmpty()) System.out.println("No hay recomendaciones por ciudad.");
                        else recs.forEach(System.out::println);
                        break;
                    case "8":
                        System.out.print("Nombre: ");
                        String rp = sc.nextLine().trim();
                        List<String> recp = app.recommendByProfession(rp);
                        if (recp.isEmpty()) System.out.println("No hay recomendaciones por profesion.");
                        else recp.forEach(System.out::println);
                        break;
                    case "9":
                        System.out.println("Total personas: " + app.totalPeople());
                        System.out.println("Total relaciones (AMIGO_DE count): " + app.totalFriendships());
                        break;
                    case "0":
                        System.out.println("Saliendo...");
                        app.close();
                        sc.close();
                        return;
                    default:
                        System.out.println("Opción inválida.");
                }
                System.out.println();
            }
        } catch (NoSuchElementException e) {
            System.out.println("Entrada interrumpida. Saliendo.");
        } finally {
            app.close();
            sc.close();
        }
    }
}
