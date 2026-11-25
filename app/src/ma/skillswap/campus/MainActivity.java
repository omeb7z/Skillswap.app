package ma.skillswap.campus;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Enveloppe Android directe de SkillSwap Campus.
 *
 * L'application charge le site dans une WebView sans barre d'adresse. Au
 * premier lancement, elle demande l'adresse HTTPS du campus afin de rester
 * utilisable avec n'importe quel domaine InfinityFree.
 */
public final class MainActivity extends Activity {
    private static final String PREFS = "skillswap_campus";
    private static final String CLE_URL = "site_url";

    /**
     * Adresse facultative intégrée à la compilation. Laissez vide pour que
     * l'écran de premier lancement demande l'adresse HTTPS du campus.
     */
    private static final String URL_PAR_DEFAUT = "https://skillswap.site.je/";
    private static final String COULEUR_FOND = "#0d0a1d";
    private static final String COULEUR_CARTE = "#191431";
    private static final String COULEUR_ACCENT = "#f2b134";
    private static final String COULEUR_TEXTE = "#f5f2ff";
    private static final String COULEUR_DOUX = "#bcb6d5";

    private SharedPreferences preferences;
    private FrameLayout racine;
    private WebView webView;
    private LinearLayout vueErreur;
    private String urlCourante = "";

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        configurerFenetre();

        String url = preferences.getString(CLE_URL, "");
        if ((url == null || url.trim().isEmpty()) && !URL_PAR_DEFAUT.isEmpty()) {
            String urlParDefaut = normaliserUrl(URL_PAR_DEFAUT);
            if (urlParDefaut != null) {
                preferences.edit().putString(CLE_URL, urlParDefaut).apply();
                url = urlParDefaut;
            }
        }
        if (url == null || url.trim().isEmpty()) {
            afficherConfiguration(null);
        } else {
            afficherSite(url);
        }
    }

    private void configurerFenetre() {
        Window fenetre = getWindow();
        fenetre.setStatusBarColor(Color.parseColor(COULEUR_FOND));
        fenetre.setNavigationBarColor(Color.parseColor(COULEUR_FOND));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            fenetre.getDecorView().setSystemUiVisibility(0);
        }
    }

    private int dp(int valeur) {
        return Math.round(valeur * getResources().getDisplayMetrics().density);
    }

    private TextView texte(String valeur, int tailleSp, int couleur, boolean gras) {
        TextView vue = new TextView(this);
        vue.setText(valeur);
        vue.setTextSize(tailleSp);
        vue.setTextColor(couleur);
        if (gras) {
            vue.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        vue.setLineSpacing(dp(3), 1f);
        return vue;
    }

    private Button bouton(String libelle, boolean principal) {
        Button vue = new Button(this);
        vue.setText(libelle);
        vue.setTextSize(15);
        vue.setAllCaps(false);
        vue.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        vue.setMinHeight(dp(52));
        vue.setPadding(dp(18), dp(10), dp(18), dp(10));
        if (principal) {
            vue.setTextColor(Color.parseColor("#2a1b00"));
            vue.setBackgroundColor(Color.parseColor(COULEUR_ACCENT));
        } else {
            vue.setTextColor(Color.parseColor(COULEUR_TEXTE));
            vue.setBackgroundColor(Color.parseColor(COULEUR_CARTE));
        }
        return vue;
    }

    private void afficherConfiguration(String erreur) {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        ScrollView defilement = new ScrollView(this);
        defilement.setFillViewport(true);
        defilement.setBackgroundColor(Color.parseColor(COULEUR_FOND));

        LinearLayout contenu = new LinearLayout(this);
        contenu.setOrientation(LinearLayout.VERTICAL);
        contenu.setGravity(Gravity.CENTER_HORIZONTAL);
        contenu.setPadding(dp(28), dp(42), dp(28), dp(36));
        defilement.addView(contenu, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ImageView icone = new ImageView(this);
        icone.setImageResource(R.drawable.ic_launcher);
        contenu.addView(icone, new LinearLayout.LayoutParams(dp(92), dp(92)));

        TextView titre = texte("SkillSwap Campus", 30, Color.parseColor(COULEUR_TEXTE), true);
        titre.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsTitre = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsTitre.topMargin = dp(22);
        contenu.addView(titre, paramsTitre);

        TextView sousTitre = texte("La banque du temps de l'EST Béni Mellal", 15,
                Color.parseColor(COULEUR_ACCENT), false);
        sousTitre.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsSousTitre = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsSousTitre.topMargin = dp(6);
        contenu.addView(sousTitre, paramsSousTitre);

        TextView explication = texte(
                "Indiquez l'adresse HTTPS de votre site déployé. Elle sera mémorisée sur cet appareil.",
                15, Color.parseColor(COULEUR_DOUX), false);
        explication.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsExplication = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsExplication.topMargin = dp(22);
        contenu.addView(explication, paramsExplication);

        EditText champ = new EditText(this);
        champ.setHint("https://votre-campus.infinityfreeapp.com/");
        champ.setHintTextColor(Color.parseColor("#7d7699"));
        champ.setTextColor(Color.parseColor(COULEUR_TEXTE));
        champ.setTextSize(15);
        champ.setSingleLine(true);
        champ.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        champ.setPadding(dp(14), dp(12), dp(14), dp(12));
        champ.setBackgroundColor(Color.parseColor(COULEUR_CARTE));
        LinearLayout.LayoutParams paramsChamp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsChamp.topMargin = dp(20);
        contenu.addView(champ, paramsChamp);

        TextView message = texte("", 13, Color.parseColor("#ff9a9a"), false);
        message.setVisibility(erreur == null ? View.GONE : View.VISIBLE);
        message.setText(erreur == null ? "" : erreur);
        LinearLayout.LayoutParams paramsMessage = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsMessage.topMargin = dp(8);
        contenu.addView(message, paramsMessage);

        Button ouvrir = bouton("Ouvrir le campus", true);
        LinearLayout.LayoutParams paramsOuvrir = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsOuvrir.topMargin = dp(16);
        contenu.addView(ouvrir, paramsOuvrir);

        TextView note = texte(
                "L'application a besoin d'une connexion Internet et d'un certificat HTTPS valide. "
                        + "Pour changer d'adresse plus tard, appuyez longuement sur la page du campus.",
                12, Color.parseColor(COULEUR_DOUX), false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsNote = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsNote.topMargin = dp(20);
        contenu.addView(note, paramsNote);

        ouvrir.setOnClickListener(v -> {
            String candidate = normaliserUrl(champ.getText().toString());
            if (candidate == null) {
                message.setText("Utilisez une adresse HTTPS valide, par exemple https://mon-campus.infinityfreeapp.com/.");
                message.setVisibility(View.VISIBLE);
                return;
            }
            preferences.edit().putString(CLE_URL, candidate).apply();
            afficherSite(candidate);
        });

        setContentView(defilement);
    }

    /** Accepte uniquement HTTPS et ajoute le schéma si l'utilisateur l'a oublié. */
    private String normaliserUrl(String brute) {
        if (brute == null) {
            return null;
        }
        String valeur = brute.trim();
        if (valeur.isEmpty()) {
            return null;
        }
        if (valeur.startsWith("http://")) {
            return null;
        }
        if (!valeur.startsWith("https://")) {
            valeur = "https://" + valeur;
        }
        if (valeur.contains(" ")) {
            return null;
        }
        Uri uri = Uri.parse(valeur);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isEmpty()) {
            return null;
        }
        return valeur;
    }

    private void afficherSite(String url) {
        urlCourante = url;
        racine = new FrameLayout(this);
        racine.setBackgroundColor(Color.parseColor(COULEUR_FOND));

        webView = new WebView(this);
        configurerWebView(webView);
        racine.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        vueErreur = construireVueErreur();
        FrameLayout.LayoutParams paramsErreur = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        racine.addView(vueErreur, paramsErreur);
        vueErreur.setVisibility(View.GONE);

        setContentView(racine);
        webView.loadUrl(url);
    }

    private void configurerWebView(WebView vue) {
        WebSettings reglages = vue.getSettings();
        reglages.setJavaScriptEnabled(true);
        reglages.setDomStorageEnabled(true);
        reglages.setDatabaseEnabled(true);
        reglages.setUseWideViewPort(true);
        reglages.setLoadWithOverviewMode(true);
        reglages.setSupportZoom(false);
        reglages.setBuiltInZoomControls(false);
        reglages.setDisplayZoomControls(false);
        reglages.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        reglages.setUserAgentString(reglages.getUserAgentString() + " SkillSwapCampus/1.0");
        vue.setBackgroundColor(Color.parseColor(COULEUR_FOND));
        vue.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        vue.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri destination = request.getUrl();
                String schema = destination.getScheme();
                if ("http".equalsIgnoreCase(schema) || "https".equalsIgnoreCase(schema)) {
                    Uri source = Uri.parse(urlCourante);
                    if (destination.getHost() != null && destination.getHost().equalsIgnoreCase(source.getHost())) {
                        return false;
                    }
                    ouvrirExterne(destination);
                    return true;
                }
                ouvrirExterne(destination);
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                if (vueErreur != null) {
                    vueErreur.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame() && vueErreur != null) {
                    vueErreur.setVisibility(View.VISIBLE);
                }
            }
        });
        vue.setWebChromeClient(new WebChromeClient());

        vue.setOnLongClickListener(v -> {
            WebView.HitTestResult resultat = vue.getHitTestResult();
            int type = resultat == null ? 0 : resultat.getType();
            if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE
                    || type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                    || type == WebView.HitTestResult.EDIT_TEXT_TYPE) {
                return false;
            }
            proposerChangementAdresse();
            return true;
        });
    }

    private void ouvrirExterne(Uri destination) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, destination));
        } catch (Exception ignore) {
            // Aucun navigateur ou application adaptée : on reste sur le campus.
        }
    }

    private LinearLayout construireVueErreur() {
        LinearLayout conteneur = new LinearLayout(this);
        conteneur.setOrientation(LinearLayout.VERTICAL);
        conteneur.setGravity(Gravity.CENTER_HORIZONTAL);
        conteneur.setPadding(dp(30), dp(30), dp(30), dp(30));
        conteneur.setBackgroundColor(Color.parseColor(COULEUR_FOND));

        ImageView icone = new ImageView(this);
        icone.setImageResource(R.drawable.ic_launcher);
        conteneur.addView(icone, new LinearLayout.LayoutParams(dp(78), dp(78)));

        TextView titre = texte("Campus injoignable", 26, Color.parseColor(COULEUR_TEXTE), true);
        titre.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsTitre = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsTitre.topMargin = dp(20);
        conteneur.addView(titre, paramsTitre);

        TextView explication = texte(
                "Vérifiez la connexion Internet et l'adresse du site, puis réessayez.",
                15, Color.parseColor(COULEUR_DOUX), false);
        explication.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsExplication = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsExplication.topMargin = dp(10);
        conteneur.addView(explication, paramsExplication);

        Button reessayer = bouton("Réessayer", true);
        LinearLayout.LayoutParams paramsReessayer = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsReessayer.topMargin = dp(24);
        paramsReessayer.leftMargin = dp(10);
        paramsReessayer.rightMargin = dp(10);
        conteneur.addView(reessayer, paramsReessayer);
        reessayer.setOnClickListener(v -> {
            if (webView != null) {
                vueErreur.setVisibility(View.GONE);
                webView.loadUrl(urlCourante);
            }
        });

        Button changer = bouton("Changer l'adresse du site", false);
        LinearLayout.LayoutParams paramsChanger = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsChanger.topMargin = dp(10);
        paramsChanger.leftMargin = dp(10);
        paramsChanger.rightMargin = dp(10);
        conteneur.addView(changer, paramsChanger);
        changer.setOnClickListener(v -> proposerChangementAdresse());

        return conteneur;
    }

    private void proposerChangementAdresse() {
        new AlertDialog.Builder(this)
                .setTitle("Adresse du campus")
                .setMessage("Adresse actuelle :\n" + urlCourante + "\n\nChanger l'adresse du site ?")
                .setPositiveButton("Changer", (dialogue, choix) -> {
                    preferences.edit().remove(CLE_URL).apply();
                    afficherConfiguration(null);
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
            webView.pauseTimers();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.resumeTimers();
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            if (racine != null) {
                racine.removeView(webView);
            }
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
