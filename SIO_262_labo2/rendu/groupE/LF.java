package ch.heig.sio.lab2.groupE;

import ch.heig.sio.lab2.coloring.Coloring;
import ch.heig.sio.lab2.coloring.ColoringAlgorithm;
import ch.heig.sio.lab2.graph.Graph;

import java.util.Arrays;

/**
 * Implémentation de l'heuristique Largest First (LF).
 *
 * Les sommets sont triés par degré décroissant à l'aide
 * du tri par comptage, puis colorés dans cet ordre.
 */
public final class LF implements ColoringAlgorithm {

    @Override
    public Coloring color(Graph graph) {
        int n = graph.vertexCount();

        // Calculer le degré de chaque sommet
        int[] degrees = new int[n];
        int[] keys = new int[n];
        int[] count = new int[n];

        for (int v = 0; v < n; v++) {
            degrees[v] = graph.degree(v);

            // Inverser la clé pour obtenir les degrés décroissants
            keys[v] = (n - 1) - degrees[v];

            count[keys[v]]++;
        }

        for (int k = 1; k < n; k++) {
            count[k] += count[k - 1];
        }

        // Tableau des sommets triés.
        int[] order = new int[n];

        // Parcourir les sommets en sens inverse
        for (int v = n - 1; v >= 0; v--) {
            int key = keys[v];

            count[key]--;
            order[count[key]] = v;
        }

        // -1 signifie que le sommet n'est pas encore colorié
        int[] colors = new int[n];
        Arrays.fill(colors, -1);

        // Pour chaque couleur, mémoriser le compteur du sommet pour lequel cette couleur est indisponible
        int[] indispo = new int[n];

        // Identifiant du sommet courant
        int c = 1;

        // Colorier les sommets
        for (int u : order) {

            // Marquer les couleurs utilisées par les voisins déjà coloriés
            for (int i = 0; i < degrees[u]; i++) {
                int v = graph.neighbor(u, i);

                if (colors[v] != -1) {
                    indispo[colors[v]] = c;
                }
            }

            // Rechercher la première couleur dispo
            int k = 0;
            while (k < n && indispo[k] == c) {
                k++;
            }

            // Un sommet ne peut avoir plus de n - 1 voisins
            if (k == n) throw new IllegalStateException("Aucune couleur disponible pour le sommet " + u);

            colors[u] = k;
            c++;
        }

        // Retourner la coloration
        return new Coloring(colors);
    }

    @Override
    public String name() {
        return "LF";
    }
}

