package ch.heig.sio.lab3.groupX;

import com.google.ortools.Loader;
import com.google.ortools.linearsolver.*;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

/**
 * SIO - 2026-2027, travail pratique n° 3
 * Modélisation et résolution d'un problème de confection d'horaire.
 *
 * @author
 * @author
 */
public class Horaire {
  static {
    // Chargement des bibliothèques natives
    Loader.loadNativeLibraries();
    // Utilisation de points décimaux
    Locale.setDefault(Locale.US);
  }

  private static final double INF = MPSolver.infinity();
  private static final int N_PERIODES = 50;  // périodes de la grille horaire : 0 à 49
  static ArrayList<Groupe> groupes = null;
  static ArrayList<Lecon> lecons = null;
  static ArrayList<Prof> profs = null;

  public static void main(String[] args) {
    // Lecture des données
    lire_donnees("./data/horaire-data.json");

    System.out.println("Nombre de profs   : " + profs.size());
    System.out.println("Nombre de groupes : " + groupes.size());
    System.out.println("Nombre de leçons  : " + lecons.size());

    // Création d'un solveur
    MPSolver solver = MPSolver.createSolver("SCIP");
    if (solver == null) {
      System.out.println("Impossible de créer le solveur SCIP");
      return;
    }

    // Partie 1

    // Création des variables

    // Utiliser x_lecon_periode comme nom
    // p. ex. : x_MAD-B-C1_14 pour la leçon MAD-B-C1 et la période 14

    // Stocker vos variables dans une table de hachage nom_variable -> MPVariable
    // HashMap<String, MPVariable> xVars = new HashMap<>();

    // Ajout des contraintes

    // Ajout de l'objectif A

    // Optimisation

    // Stockage, affichage et exportation de la solution
    afficher_horaire();

    // Pour changer d'objectif (en conservant les variables et les contraintes),
    // 1. Réinitialiser les coefficients et le sens d'optimisation avec objective.clear()
    // 2. Définir les nouveaux coefficients et le sens d'optimisation
    // 3. Réoptimiser
    // 4. Vider l'ancienne solution :
    //    for (Lecon lecon : lecons)
    //      lecon.retirer();
    // 5. Stocker, afficher et exporter le nouvel horaire

    // Partie 2

    // à compléter

    afficher_horaire();

  }

  /**
   * Lit le fichier JSON des données du problème et remplit les trois listes statiques
   * {@code groupes}, {@code lecons} et {@code profs}.
   * <p>
   * Le fichier contient trois tableaux :
   * <ul>
   *   <li>{@code groupes} : nom, effectif et noms des leçons suivies par chaque groupe ;</li>
   *   <li>{@code lecons} : nom, durée (en périodes) et noms des enseignants de chaque leçon ;</li>
   *   <li>{@code profs} : nom et périodes d'indisponibilité (0-49) de chaque enseignant.</li>
   * </ul>
   * Les leçons sont créées sans solution (période de début à -1).
   * En cas d'erreur de lecture ou d'analyse du fichier, la trace de l'erreur est affichée
   * et le programme se termine.
   *
   * @param filename chemin du fichier JSON, encodé en UTF-8
   */
  @SuppressWarnings("unchecked")
  static void lire_donnees(String filename) {
    JSONParser jp = new JSONParser();

    try (InputStreamReader isr = new InputStreamReader(new FileInputStream(filename), StandardCharsets.UTF_8)) {
      JSONObject json = (JSONObject) jp.parse(isr);

      // Groupes d'étudiants
      JSONArray ja_groupes = (JSONArray) json.get("groupes");
      groupes = new ArrayList<>(ja_groupes.size());
      for (Object o : ja_groupes) {
        JSONObject jo_groupe = (JSONObject) o;
        String nom = (String) jo_groupe.get("groupe_nom");
        long effectif = (long) jo_groupe.get("effectif");
        ArrayList<String> lecons_suivies = (JSONArray) jo_groupe.get("lecons_suivies");
        groupes.add(new Groupe(nom, lecons_suivies, (int) effectif));
      }

      // Leçons
      JSONArray ja_lecons = (JSONArray) json.get("lecons");
      lecons = new ArrayList<>(ja_lecons.size());
      for (Object o : ja_lecons) {
        JSONObject jo_lecon = (JSONObject) o;
        String lecon_nom = (String) jo_lecon.get("lecon_nom");
        long duree = (long) jo_lecon.get("duree");
        ArrayList<String> enseignants = (JSONArray) jo_lecon.get("profs");
        lecons.add(new Lecon(lecon_nom, (int) duree, enseignants));
      }

      // Enseignants et leurs indisponibilités
      JSONArray ja_profs = (JSONArray) json.get("profs");
      profs = new ArrayList<>(ja_profs.size());
      for (Object o : ja_profs) {
        JSONObject jo_prof = (JSONObject) o;
        String prof_nom = (String) jo_prof.get("prof_nom");
        ArrayList<Integer> indispo = new ArrayList<>();
        for (Object o1 : (JSONArray) jo_prof.get("indisponible"))
          indispo.add((int) (long) (Long) o1);
        profs.add(new Prof(prof_nom, indispo));
      }
    } catch (IOException | ParseException e) {
      e.printStackTrace();
      System.exit(1);
    }
  }

  /**
   * Affiche la solution courante (périodes de début stockées dans les leçons) :
   * une grille par groupe d'étudiants, puis une grille par enseignant.
   * Dans la grille d'un enseignant, ses périodes d'indisponibilité sont marquées XXXXXX.
   * Permet de vérifier visuellement la solution : une case contenant plusieurs leçons
   * révèle un conflit, et une leçon non placée ou hors grille est signalée.
   */
  static void afficher_horaire() {

    for (Groupe groupe : groupes) {
      afficher_grille("GROUPE " + groupe.nom() + " : ", groupe.lecons(), null);
    }

    for (Prof prof : profs) {
      // Leçons dans lesquelles intervient cet enseignant
      ArrayList<String> leconsDuProf = new ArrayList<>();
      for (Lecon lecon : lecons)
        if (lecon.profs().contains(prof.prof_nom()))
          leconsDuProf.add(lecon.lecon_nom());
      afficher_grille("ENSEIGNANT " + prof.prof_nom() + " : ", leconsDuProf, prof.indisponible());
    }
  }

  /**
   * Affiche le placement d'un ensemble de leçons sous forme d'une grille (10 périodes x 5 jours).
   * Chaque leçon occupe, à partir de sa période de début, autant de cases consécutives
   * que sa durée. Les messages signalant des anomalies (leçon non placée, leçon qui déborde
   * de la journée) sont affichés avant la grille.
   *
   * @param header              titre affiché au-dessus de la grille
   * @param leconsAafficher     noms des leçons à représenter (les autres sont ignorées)
   * @param indisponibilites    périodes (0-49) à marquer comme indisponibles,
   *                            ou {@code null} s'il n'y en a pas
   */
  static void afficher_grille(String header, ArrayList<String> leconsAafficher, ArrayList<Integer> indisponibilites) {

    System.out.println("---------------|----------|----------|----------|----------|");
    System.out.println("|   " + header);
    System.out.println("|---|--LUNDI---|--MARDI---|-MERCREDI-|--JEUDI---|-VENDREDI-|");

    // grille[période dans la journée][jour] : contenu textuel de chaque case
    String[][] grille = new String[10][5];
    for (int i = 0; i < 10; i++)
      for (int j = 0; j < 5; j++)
        grille[i][j] = "| ";

    // Placement des leçons (la solution d'une leçon est sa période de début, -1 si absente)
    for (Lecon lecon : lecons) {
      if (!leconsAafficher.contains(lecon.lecon_nom())) continue;

      if (!lecon.estPlacee())
        System.out.println("Leçon " + lecon.lecon_nom() + " pas placée !");
      else {
        int v = lecon.periode();
        for (int k = 0; k < lecon.duree(); k++) {
          if (((v % 10) + k) > 9)
            System.out.println("Leçon " + lecon.lecon_nom() + " placée en dehors de la grille ! (période " + v + " durée " + lecon.duree() + ")");
          else
            // Si la case est déjà occupée, les noms sont concaténés : signe d'un conflit
            grille[(v % 10) + k][(v + k) / 10] += lecon.lecon_nom();
        }
      }
    }

    // Marquage des périodes d'indisponibilité
    if (indisponibilites != null) {
      for (Integer v : indisponibilites) {
        grille[v % 10][v / 10] += "XXXXXX";
      }
    }

    // Affichage : chaque case est complétée par des espaces jusqu'à 10 caractères
    for (int i = 0; i < 10; i++) {
      System.out.print("| " + i + " ");
      for (int j = 0; j < 5; j++) {
        if (grille[i][j].length() < 10)
          grille[i][j] += " ".repeat(10 - grille[i][j].length());
        System.out.print(grille[i][j] + " ");
      }
      System.out.println("|");
    }
  }

}

// ---------------------------------------------------------------------
// Données du problème
// ---------------------------------------------------------------------

/**
 * Groupe d'étudiants.
 *
 * @param nom      nom du groupe
 * @param lecons   noms des leçons suivies par le groupe
 * @param effectif nombre d'étudiants du groupe
 */
record Groupe(String nom, ArrayList<String> lecons, int effectif) {
}

/**
 * Enseignant.
 *
 * @param prof_nom     nom (code) de l'enseignant
 * @param indisponible périodes (0-49) pendant lesquelles il ne peut donner aucune leçon
 */
record Prof(String prof_nom, ArrayList<Integer> indisponible) {
}

/**
 * Leçon à placer dans la grille horaire.
 * Contient les données de la leçon ainsi que la période de début de la leçon
 * une fois le problème résolu. Cette valeur est modifiable, contrairement aux données.
 */
class Lecon {
  private final String lecon_nom;
  private final int duree;               // durée, en nombre de périodes consécutives
  private final ArrayList<String> profs; // noms des enseignants (la liste peut être vide)
  private int periode = -1;              // solution : période de début (0-49), -1 si non placée

  Lecon(String lecon_nom, int duree, ArrayList<String> profs) {
    this.lecon_nom = lecon_nom;
    this.duree = duree;
    this.profs = profs;
  }

  /** @return le nom de la leçon (p. ex. MAD-B-C1) */
  String lecon_nom() {
    return lecon_nom;
  }

  /** @return la durée de la leçon, en périodes */
  int duree() {
    return duree;
  }

  /** @return les noms des enseignants de la leçon (liste éventuellement vide) */
  ArrayList<String> profs() {
    return profs;
  }

  /**
   * Place la leçon : enregistre sa période de début dans la solution.
   *
   * @param periode période (0-49) à laquelle la leçon débute
   */
  void placer(int periode) {
    this.periode = periode;
  }

  /** @return la période de début de la leçon dans la solution, ou -1 si elle n'est pas placée */
  int periode() {
    return periode;
  }

  /** @return {@code true} si la leçon est placée dans la solution */
  boolean estPlacee() {
    return periode != -1;
  }

  /** Retire la leçon de la solution : elle redevient « non placée ». */
  void retirer() {
    this.periode = -1;
  }
}