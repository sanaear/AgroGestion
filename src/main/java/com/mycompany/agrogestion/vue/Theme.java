package com.mycompany.agrogestion.vue;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.UIManager.LookAndFeelInfo;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Thème visuel « agro » de l'application : couleurs, polices et styles des composants.
 * Tout le style est centralisé ici : pour changer l'apparence, on ne modifie que cette classe.
 */
public final class Theme {

    // --- Palette ---
    public static final Color VERT_FORET = new Color(0x2F5D3A);
    public static final Color VERT = new Color(0x4C8B3F);
    public static final Color VERT_CLAIR = new Color(0xE3EEDB);
    public static final Color CREME = new Color(0xF6F3EA);
    public static final Color BLANC = Color.WHITE;
    public static final Color TERRE = new Color(0x8A5A2B);
    public static final Color EPI = new Color(0xC98A1A);
    public static final Color EAU = new Color(0x2F7F86);
    public static final Color ROUGE = new Color(0xB3412E);
    public static final Color TEXTE = new Color(0x27382C);
    public static final Color TEXTE_DOUX = new Color(0x6B7A6C);
    public static final Color BORDURE = new Color(0xD3DCCB);
    private static final Color LIGNE_PAIRE = new Color(0xF3F7EE);
    private static final Color SELECTION = new Color(0xC5DDB6);

    private Theme() {
    }

    /** À appeler une seule fois, tout au début du main, avant de créer la moindre fenêtre. */
    public static void appliquer() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        // Couleurs de base du look Nimbus (à définir AVANT de l'activer)
        UIManager.put("nimbusBase", VERT_FORET);
        UIManager.put("nimbusBlueGrey", new Color(0x9DB394));
        UIManager.put("control", CREME);
        UIManager.put("nimbusLightBackground", BLANC);
        UIManager.put("nimbusSelectionBackground", VERT);
        UIManager.put("nimbusFocus", VERT);
        UIManager.put("text", TEXTE);
        try {
            for (LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // on garde le look par défaut si Nimbus n'est pas disponible
        }

        UIManager.put("Panel.background", CREME);
        UIManager.put("OptionPane.background", CREME);
        UIManager.put("Table.alternateRowColor", LIGNE_PAIRE);
        UIManager.put("Label.foreground", TEXTE);

        // Police unique pour toute l'application
        String famille = police();
        List<Object> cles = Collections.list(UIManager.getDefaults().keys());
        for (Object cle : cles) {
            Object valeur = UIManager.get(cle);
            if (valeur instanceof FontUIResource) {
                Font f = (Font) valeur;
                UIManager.put(cle, new FontUIResource(new Font(famille, f.getStyle(), 13)));
            }
        }
    }

    private static String police() {
        List<String> disponibles = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String nom : new String[]{"Segoe UI", "Helvetica Neue", "Ubuntu", "Noto Sans", "DejaVu Sans"}) {
            if (disponibles.contains(nom)) {
                return nom;
            }
        }
        return Font.SANS_SERIF;
    }

    // --- Application du style à un écran entier ---

    /**
     * Parcourt tous les composants de l'écran et applique le style : boutons colorés, tableaux
     * rayés avec en-tête vert, cadres des zones de défilement. À appeler à la fin du constructeur.
     */
    public static void decorer(Container racine) {
        for (Component c : racine.getComponents()) {
            if (c instanceof JButton) {
                styleBouton((JButton) c);
            } else if (c instanceof JTable) {
                tableau((JTable) c);
            } else if (c instanceof JScrollPane) {
                ((JScrollPane) c).setBorder(BorderFactory.createLineBorder(BORDURE));
                ((JScrollPane) c).getViewport().setBackground(BLANC);
            } else if (c instanceof JSplitPane) {
                JSplitPane split = (JSplitPane) c;
                split.setBorder(null);
                split.setDividerSize(8);
            }
            if (c instanceof Container) {
                decorer((Container) c);
            }
        }
    }

    /** Choisit la couleur d'un bouton d'après son texte. */
    private static void styleBouton(JButton b) {
        String t = b.getText() == null ? "" : b.getText().toLowerCase(Locale.ROOT);
        if (t.contains("supprimer")) {
            bouton(b, ROUGE, false);
        } else if (t.contains("actualiser") || t.contains("modifier")) {
            bouton(b, VERT_FORET, true);
        } else if (t.contains("sortie")) {
            bouton(b, TERRE, false);
        } else {
            bouton(b, VERT, false);
        }
    }

    /** Bouton plat à coins arrondis : plein (couleur de fond) ou « contour » (fond blanc). */
    public static void bouton(JButton b, Color couleur, boolean contour) {
        b.setUI(new BoutonUI(couleur, contour));
        b.setOpaque(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setForeground(contour ? couleur : BLANC);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Tableau moderne : lignes hautes et rayées, en-tête vert, sélection vert pâle. */
    public static void tableau(JTable t) {
        t.setRowHeight(30);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(BORDURE);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setBackground(BLANC);
        t.setSelectionBackground(SELECTION);
        t.setSelectionForeground(TEXTE);
        t.setFillsViewportHeight(true);
        if (t.getDefaultRenderer(Object.class) instanceof UIResource) {
            t.setDefaultRenderer(Object.class, new RenduLigne());
        }
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new RenduEntete());
        h.setPreferredSize(new Dimension(0, 36));
    }

    /** Couleur de fond d'une ligne de tableau (alternance blanc / vert très pâle). */
    public static Color fondLigne(int ligne) {
        return ligne % 2 == 0 ? BLANC : LIGNE_PAIRE;
    }

    /** Petit titre de section (utilisé dans le tableau de bord). */
    public static JLabel titreSection(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 15f));
        l.setForeground(VERT_FORET);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 8, 0));
        return l;
    }

    // --- Rendus de tableau ---

    private static class RenduLigne extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean selectionnee,
                boolean focus, int ligne, int colonne) {
            super.getTableCellRendererComponent(t, valeur, selectionnee, false, ligne, colonne);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            setOpaque(true);
            setForeground(TEXTE);
            setBackground(selectionnee ? SELECTION : fondLigne(ligne));
            return this;
        }
    }

    private static class RenduEntete extends DefaultTableCellRenderer {

        RenduEntete() {
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean selectionnee,
                boolean focus, int ligne, int colonne) {
            super.getTableCellRendererComponent(t, valeur, false, false, ligne, colonne);
            setOpaque(true);
            setBackground(VERT_FORET);
            setForeground(BLANC);
            setFont(getFont().deriveFont(Font.BOLD));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            return this;
        }
    }

    // --- Bouton arrondi ---

    private static class BoutonUI extends BasicButtonUI {

        private final Color couleur;
        private final boolean contour;

        BoutonUI(Color couleur, boolean contour) {
            this.couleur = couleur;
            this.contour = contour;
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = c.getWidth();
            int h = c.getHeight();
            if (contour) {
                g2.setColor(m.isPressed() ? VERT_CLAIR : (m.isRollover() ? new Color(0xF0F6EA) : BLANC));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
                g2.setColor(b.isEnabled() ? couleur : BORDURE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
            } else {
                Color fond = couleur;
                if (!b.isEnabled()) {
                    fond = BORDURE;
                } else if (m.isPressed()) {
                    fond = couleur.darker().darker();
                } else if (m.isRollover()) {
                    fond = couleur.darker();
                }
                g2.setColor(fond);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            }
            g2.dispose();
            super.paint(g, c);
        }
    }

    // --- Onglets ---

    /** Onglets plats : l'onglet actif est vert, les autres vert pâle. */
    public static class OngletsUI extends BasicTabbedPaneUI {

        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabPane.setOpaque(true);
            tabInsets = new Insets(9, 22, 9, 22);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            tabAreaInsets = new Insets(10, 10, 0, 10);
            contentBorderInsets = new Insets(3, 0, 0, 0);
        }

        @Override
        protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isSelected ? VERT : VERT_CLAIR);
            g2.fillRoundRect(x + 2, y, w - 4, h + 12, 12, 12);
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                int x, int y, int w, int h, boolean isSelected) {
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int tabPlacement, java.awt.Rectangle[] rects,
                int tabIndex, java.awt.Rectangle iconRect, java.awt.Rectangle textRect, boolean isSelected) {
        }

        @Override
        protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                int tabIndex, String title, java.awt.Rectangle textRect, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(font);
            g2.setColor(isSelected ? BLANC : VERT_FORET);
            g2.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            g2.dispose();
        }

        @Override
        protected void paintContentBorderTopEdge(Graphics g, int tabPlacement, int selectedIndex,
                int x, int y, int w, int h) {
            g.setColor(VERT);
            g.fillRect(x, y, w, 3);
        }

        @Override
        protected void paintContentBorderLeftEdge(Graphics g, int tabPlacement, int selectedIndex,
                int x, int y, int w, int h) {
        }

        @Override
        protected void paintContentBorderRightEdge(Graphics g, int tabPlacement, int selectedIndex,
                int x, int y, int w, int h) {
        }

        @Override
        protected void paintContentBorderBottomEdge(Graphics g, int tabPlacement, int selectedIndex,
                int x, int y, int w, int h) {
        }
    }

    // --- Bandeau du haut ---

    /** Bandeau vert dégradé avec logo (une feuille dessinée en Java2D), titre et date du jour. */
    public static class Entete extends JPanel {

        public Entete() {
            setPreferredSize(new Dimension(0, 70));
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, VERT_FORET, w, 0, VERT));
            g2.fillRect(0, 0, w, h);

            // Logo : une feuille
            int x = 22;
            int y = h / 2 - 18;
            Path2D feuille = new Path2D.Double();
            feuille.moveTo(x, y + 36);
            feuille.curveTo(x, y + 10, x + 16, y, x + 36, y);
            feuille.curveTo(x + 36, y + 22, x + 20, y + 36, x, y + 36);
            feuille.closePath();
            g2.setColor(new Color(0xE9C46A));
            g2.fill(feuille);
            g2.setColor(VERT_FORET);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 3, y + 33, x + 26, y + 10);

            Font base = getFont();
            g2.setColor(BLANC);
            g2.setFont(base.deriveFont(Font.BOLD, 24f));
            g2.drawString("AgroGestion", x + 52, h / 2 + 2);
            g2.setColor(VERT_CLAIR);
            g2.setFont(base.deriveFont(Font.PLAIN, 12f));
            g2.drawString("Gestion de l'exploitation agricole", x + 54, h / 2 + 20);

            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH));
            g2.setFont(base.deriveFont(Font.PLAIN, 13f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(date, w - fm.stringWidth(date) - 24, h / 2 + 5);
            g2.setComposite(AlphaComposite.SrcOver);
            g2.dispose();
        }
    }
}