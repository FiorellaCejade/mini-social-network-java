# Mini Social Network

Descripción
Aplicación de consola en Java que usa Neo4j como base de datos de grafos.

Requisitos
- Java 11 o superior
- Maven
- Neo4j (se sugiere ejecutarlo en Docker)

Ejecutar Neo4j con Docker
docker run --name neo4j-social -p 7474:7474 -p 7687:7687 -d -e NEO4J_AUTH=neo4j/password123 neo4j:5

Compilar y ejecutar con Maven
mvn compile
mvn exec:java

O ejecutar con javac/java si preferís gestionar dependencias manualmente.

Uso
El programa muestra un menú para gestionar personas y amistades, y obtener recomendaciones por ciudad y por profesion.

Git push (ejemplo ya personalizado)
cd mini-social-network-java
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin https://github.com/FiorellaCejade/mini-social-network-java.git
git push -u origin main

Preguntas teóricas

1) Por qué Neo4j es más adecuado que una base relacional
Neo4j modela nodos y relaciones de forma nativa. Las consultas que exploran relaciones son más simples y rápidas porque no requieren joins complejos. Cypher permite expresar recorridos y patrones de relaciones de forma directa, lo que facilita recomendaciones basadas en vecinos y consultas de vecinos comunes.

2) Escalabilidad y rendimiento
Si la red creciera a millones de usuarios surgirían desafíos de memoria y tiempo de respuesta en algunas consultas. Dos optimizaciones útiles son:
- Crear índices en propiedades usadas frecuentemente (por ejemplo ciudad y profesion) para acelerar búsquedas.
- Limitar y paginar resultados, y usar perfiles de consulta para optimizar patrones MATCH. También considerar particionado o sharding lógico y caches para recomendaciones frecuentes.

