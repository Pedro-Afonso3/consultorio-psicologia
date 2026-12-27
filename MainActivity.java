package com.pedro.consultorio;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    static final int TEAL = Color.parseColor("#2E6F6A");
    static final int TEAL_DARK = Color.parseColor("#245A56");
    static final int BG = Color.parseColor("#F4F6F8");
    static final int CARD = Color.WHITE;
    static final int TEXT = Color.parseColor("#1C2733");
    static final int MUTED = Color.parseColor("#6B7A88");
    static final int LINE = Color.parseColor("#DDE3E8");
    static final int AMBER_BG = Color.parseColor("#FDEEDA");
    static final int AMBER_TX = Color.parseColor("#B56A00");
    static final int GREEN_BG = Color.parseColor("#E2F2E9");
    static final int GREEN_TX = Color.parseColor("#1E7A4A");
    static final int RED = Color.parseColor("#C0392B");

    static final String URL_VERSAO =
        "https://api.github.com/repos/Pedro-Afonso3/consultorio-psicologia/contents/version.json";
    static final int VERSAO_ATUAL = 1;
    static final String VERSAO_NOME = "1.0";

    SharedPreferences prefs;
    JSONArray pacientes = new JSONArray();
    JSONArray sessoes = new JSONArray();
    String aba = "hoje";
    LinearLayout conteudo;
    LinearLayout barraAbas;
    long ultimoCheckAuto = 0;

    final SimpleDateFormat FMT_DATA = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    final SimpleDateFormat FMT_DATA_BR = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
    final String[] MESES = {"jan","fev","mar","abr","mai","jun","jul","ago","set","out","nov","dez"};
    final String[] FORMAS = {"Pix", "Cartão", "Transferência", "Dinheiro"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("consultorio", MODE_PRIVATE);
        carregar();
        montarTela();
        checarAtualizacao(false);
    }

    @Override protected void onResume() {
        super.onResume();
        if (System.currentTimeMillis() - ultimoCheckAuto > 30L * 60 * 1000)
            checarAtualizacao(false);
    }

    // ---------- dados ----------
    void carregar() {
        try {
            pacientes = new JSONArray(prefs.getString("pacientes", "[]"));
            sessoes = new JSONArray(prefs.getString("sessoes", "[]"));
        } catch (Exception e) {
            pacientes = new JSONArray();
            sessoes = new JSONArray();
        }
    }

    void salvar() {
        prefs.edit()
            .putString("pacientes", pacientes.toString())
            .putString("sessoes", sessoes.toString())
            .apply();
    }

    long novoId() {
        long id = System.currentTimeMillis();
        while (buscarPaciente(id) != null || buscarSessao(id) != null) id++;
        return id;
    }

    JSONObject buscarPaciente(long id) {
        for (int i = 0; i < pacientes.length(); i++) {
            JSONObject p = pacientes.optJSONObject(i);
            if (p != null && p.optLong("id") == id) return p;
        }
        return null;
    }

    JSONObject buscarSessao(long id) {
        for (int i = 0; i < sessoes.length(); i++) {
            JSONObject s = sessoes.optJSONObject(i);
            if (s != null && s.optLong("id") == id) return s;
        }
        return null;
    }

    String nomePaciente(long id) {
        JSONObject p = buscarPaciente(id);
        return p == null ? "(paciente removido)" : p.optString("nome", "");
    }

    List<JSONObject> listaSessoes() {
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < sessoes.length(); i++) {
            JSONObject s = sessoes.optJSONObject(i);
            if (s != null) l.add(s);
        }
        Collections.sort(l, new Comparator<JSONObject>() {
            public int compare(JSONObject a, JSONObject b) {
                String ka = a.optString("data") + a.optString("hora");
                String kb = b.optString("data") + b.optString("hora");
                return ka.compareTo(kb);
            }
        });
        return l;
    }

    String hojeStr() { return FMT_DATA.format(Calendar.getInstance().getTime()); }

    String dataBr(String iso) {
        try { return FMT_DATA_BR.format(FMT_DATA.parse(iso)); }
        catch (Exception e) { return iso; }
    }

    String dinheiro(double v) {
        return NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(v);
    }

    boolean pendente(JSONObject s) {
        String st = s.optString("status", "agendada");
        return (st.equals("concluida") || st.equals("falta")) && !s.optBoolean("pago");
    }

    // ---------- componentes ----------
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    TextView texto(String t, int tam, int cor, boolean negrito) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(tam);
        tv.setTextColor(cor);
        if (negrito) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    GradientDrawable fundo(int cor, int raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor);
        g.setCornerRadius(dp(raio));
        return g;
    }

    Button botao(String t, int corFundo, int corTexto) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextColor(corTexto);
        b.setBackground(fundo(corFundo, 10));
        b.setAllCaps(false);
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        return b;
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(fundo(CARD, 12));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(12));
        c.setLayoutParams(lp);
        return c;
    }

    EditText campo(String dica, boolean numero, boolean multilinha) {
        EditText e = new EditText(this);
        e.setHint(dica);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setBackground(fundo(Color.parseColor("#EEF2F4"), 8));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (numero) e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (multilinha) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), 0, dp(8));
        e.setLayoutParams(lp);
        return e;
    }

    Spinner spinner(String[] opcoes, String selecionado) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, opcoes);
        sp.setAdapter(ad);
        for (int i = 0; i < opcoes.length; i++)
            if (opcoes[i].equals(selecionado)) sp.setSelection(i);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), 0, dp(8));
        sp.setLayoutParams(lp);
        return sp;
    }

    TextView rotulo(String t) {
        TextView tv = texto(t, 13, MUTED, true);
        tv.setPadding(0, dp(6), 0, 0);
        return tv;
    }

    TextView tag(String t, boolean ok) {
        TextView tv = texto(t, 12, ok ? GREEN_TX : AMBER_TX, true);
        tv.setBackground(fundo(ok ? GREEN_BG : AMBER_BG, 12));
        tv.setPadding(dp(10), dp(3), dp(10), dp(3));
        return tv;
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    // ---------- estrutura ----------
    void montarTela() {
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(BG);

        LinearLayout topo = new LinearLayout(this);
        topo.setOrientation(LinearLayout.VERTICAL);
        topo.setBackgroundColor(TEAL);
        topo.setPadding(dp(20), dp(18), dp(20), dp(14));
        topo.addView(texto("🧠 Consultório", 22, Color.WHITE, true));
        topo.addView(texto("Sistema para psicólogos · v" + VERSAO_NOME, 13,
            Color.parseColor("#CFE6E2"), false));
        raiz.addView(topo);

        ScrollView scroll = new ScrollView(this);
        conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(conteudo);
        raiz.addView(scroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        barraAbas = new LinearLayout(this);
        barraAbas.setOrientation(LinearLayout.HORIZONTAL);
        barraAbas.setBackgroundColor(Color.WHITE);
        barraAbas.setPadding(dp(8), dp(8), dp(8), dp(10));
        String[][] abas = {{"hoje", "🏠 Hoje"}, {"agenda", "📅 Agenda"},
            {"pacientes", "👥 Pacientes"}, {"financeiro", "💰 Financeiro"}};
        for (String[] a : abas) {
            Button b = botao(a[1], Color.TRANSPARENT, MUTED);
            b.setTag(a[0]);
            final String destino = a[0];
            b.setOnClickListener(v -> { aba = destino; render(); });
            barraAbas.addView(b, new LinearLayout.LayoutParams(0, dp(48), 1f));
        }
        raiz.addView(barraAbas);
        setContentView(raiz);
        render();
    }

    void render() {
        for (int i = 0; i < barraAbas.getChildCount(); i++) {
            Button b = (Button) barraAbas.getChildAt(i);
            boolean ativo = aba.equals(b.getTag());
            b.setBackground(fundo(ativo ? TEAL : Color.TRANSPARENT, 12));
            b.setTextColor(ativo ? Color.WHITE : MUTED);
        }
        conteudo.removeAllViews();
        if (aba.equals("agenda")) telaAgenda();
        else if (aba.equals("pacientes")) telaPacientes();
        else if (aba.equals("financeiro")) telaFinanceiro();
        else telaHoje();
    }

    // ---------- Hoje ----------
    void telaHoje() {
        String hoje = hojeStr();
        String mes = hoje.substring(0, 7);
        int sessoesHoje = 0;
        double recebidoMes = 0, pendenteMes = 0;
        JSONObject proxima = null;
        String agora = new SimpleDateFormat("HH:mm", Locale.US)
            .format(Calendar.getInstance().getTime());
        List<JSONObject> deHoje = new ArrayList<>();
        List<JSONObject> pendencias = new ArrayList<>();
        for (JSONObject s : listaSessoes()) {
            String st = s.optString("status", "agendada");
            if (s.optString("data").equals(hoje) && !st.equals("cancelada")) {
                sessoesHoje++;
                deHoje.add(s);
            }
            if (st.equals("agendada") && proxima == null
                    && (s.optString("data").compareTo(hoje) > 0
                        || (s.optString("data").equals(hoje)
                            && s.optString("hora").compareTo(agora) >= 0)))
                proxima = s;
            if (s.optString("data").startsWith(mes)) {
                if (s.optBoolean("pago") && !st.equals("cancelada"))
                    recebidoMes += s.optDouble("valor");
                else if (pendente(s)) pendenteMes += s.optDouble("valor");
            }
            if (pendente(s)) pendencias.add(s);
        }

        if (pacientes.length() == 0) {
            LinearLayout c = card();
            c.addView(texto("Bem-vinda ao Consultório 🧠", 18, TEXT, true));
            TextView sub = texto("Cadastre seus pacientes, agende sessões e acompanhe "
                + "o financeiro. Os dados ficam salvos só neste aparelho.", 14, MUTED, false);
            sub.setPadding(0, dp(6), 0, dp(12));
            c.addView(sub);
            Button b1 = botao("＋ Cadastrar primeiro paciente", TEAL, Color.WHITE);
            b1.setOnClickListener(v -> formPaciente(null));
            c.addView(b1);
            Button b2 = botao("Ver com dados de exemplo", Color.parseColor("#EEF2F4"), TEAL_DARK);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(8), 0, 0);
            b2.setLayoutParams(lp);
            b2.setOnClickListener(v -> carregarExemplos());
            c.addView(b2);
            conteudo.addView(c);
        }

        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.addView(metricCard(String.valueOf(sessoesHoje), "sessões hoje"), peso());
        linha.addView(espaco());
        linha.addView(metricCard(dinheiro(recebidoMes), "recebido no mês"), peso());
        conteudo.addView(linha);
        LinearLayout linha2 = new LinearLayout(this);
        linha2.setOrientation(LinearLayout.HORIZONTAL);
        linha2.addView(metricCard(dinheiro(pendenteMes), "pendente no mês"), peso());
        linha2.addView(espaco());
        linha2.addView(metricCard(String.valueOf(pacientes.length()), "pacientes ativos"), peso());
        conteudo.addView(linha2);

        LinearLayout cProx = card();
        cProx.addView(texto("Próximo atendimento", 16, TEXT, true));
        if (proxima == null) {
            TextView t = texto("Nenhuma sessão agendada. Toque em Agenda para marcar.",
                14, MUTED, false);
            t.setPadding(0, dp(6), 0, 0);
            cProx.addView(t);
        } else {
            cProx.addView(linhaSessao(proxima, true));
        }
        conteudo.addView(cProx);

        LinearLayout cHoje = card();
        cHoje.addView(texto("Sessões de hoje", 16, TEXT, true));
        if (deHoje.isEmpty()) {
            TextView t = texto("Nenhuma sessão hoje.", 14, MUTED, false);
            t.setPadding(0, dp(6), 0, 0);
            cHoje.addView(t);
        } else for (JSONObject s : deHoje) cHoje.addView(linhaSessao(s, false));
        conteudo.addView(cHoje);

        if (!pendencias.isEmpty()) {
            LinearLayout cPend = card();
            cPend.addView(texto("Pagamentos pendentes", 16, TEXT, true));
            for (JSONObject s : pendencias) cPend.addView(linhaSessao(s, true));
            conteudo.addView(cPend);
        }

        conteudo.addView(secaoConfig());
    }

    LinearLayout.LayoutParams peso() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    View espaco() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(12), 1));
        return v;
    }

    LinearLayout metricCard(String valor, String rotuloTxt) {
        LinearLayout c = card();
        c.addView(texto(valor, 22, TEAL, true));
        c.addView(texto(rotuloTxt, 13, MUTED, false));
        return c;
    }

    String statusTxt(JSONObject s) {
        String st = s.optString("status", "agendada");
        if (st.equals("concluida")) return "concluída";
        if (st.equals("falta")) return "falta";
        if (st.equals("cancelada")) return "cancelada";
        return "agendada";
    }

    LinearLayout linhaSessao(final JSONObject s, boolean mostrarData) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(10), 0, dp(10));
        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        textos.addView(texto(nomePaciente(s.optLong("pacienteId")), 15, TEXT, true));
        String detalhe = (mostrarData ? dataBr(s.optString("data")) + " · " : "")
            + s.optString("hora") + " · " + s.optString("tipo", "Presencial")
            + " · " + statusTxt(s);
        textos.addView(texto(detalhe, 13, MUTED, false));
        l.addView(textos, peso());
        if (pendente(s)) l.addView(tag(dinheiro(s.optDouble("valor")), false));
        else if (s.optBoolean("pago")
                && !s.optString("status").equals("cancelada"))
            l.addView(tag("pago", true));
        l.setOnClickListener(v -> acoesSessao(s));
        return l;
    }

    // ---------- Agenda ----------
    void telaAgenda() {
        Button nova = botao("＋ Nova sessão", TEAL, Color.WHITE);
        nova.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        nova.setOnClickListener(v -> {
            if (pacientes.length() == 0) {
                toast("Cadastre um paciente primeiro 🙂");
                aba = "pacientes"; render();
            } else formSessao(null, 0);
        });
        conteudo.addView(nova);
        View e = new View(this);
        e.setLayoutParams(new LinearLayout.LayoutParams(1, dp(12)));
        conteudo.addView(e);

        String hoje = hojeStr();
        List<JSONObject> futuras = new ArrayList<>();
        List<JSONObject> passadas = new ArrayList<>();
        for (JSONObject s : listaSessoes()) {
            if (s.optString("data").compareTo(hoje) >= 0) futuras.add(s);
            else passadas.add(s);
        }
        Collections.reverse(passadas);

        LinearLayout c = card();
        c.addView(texto("Próximas sessões", 16, TEXT, true));
        if (futuras.isEmpty()) {
            TextView t = texto("Nenhuma sessão agendada.", 14, MUTED, false);
            t.setPadding(0, dp(6), 0, 0);
            c.addView(t);
        } else {
            String diaAtual = "";
            for (JSONObject s : futuras) {
                if (!s.optString("data").equals(diaAtual)) {
                    diaAtual = s.optString("data");
                    TextView d = texto(dataBr(diaAtual)
                        + (diaAtual.equals(hoje) ? " · hoje" : ""), 13, TEAL, true);
                    d.setPadding(0, dp(12), 0, 0);
                    c.addView(d);
                }
                c.addView(linhaSessao(s, false));
            }
        }
        conteudo.addView(c);

        if (!passadas.isEmpty()) {
            LinearLayout cp = card();
            cp.addView(texto("Sessões anteriores", 16, TEXT, true));
            int limite = Math.min(passadas.size(), 30);
            for (int i = 0; i < limite; i++)
                cp.addView(linhaSessao(passadas.get(i), true));
            conteudo.addView(cp);
        }
    }

    void acoesSessao(final JSONObject s) {
        final String st = s.optString("status", "agendada");
        List<String> opcoes = new ArrayList<>();
        if (!st.equals("concluida")) opcoes.add("✅ Marcar como concluída");
        if (!st.equals("falta")) opcoes.add("🚫 Marcar falta");
        if (!st.equals("cancelada")) opcoes.add("❌ Cancelar sessão");
        if (!s.optBoolean("pago") && !st.equals("cancelada"))
            opcoes.add("💰 Marcar pagamento");
        opcoes.add("📝 Evolução / anotações");
        opcoes.add("✏️ Editar sessão");
        opcoes.add("🗑 Remover sessão");
        String titulo = nomePaciente(s.optLong("pacienteId")) + "\n"
            + dataBr(s.optString("data")) + " às " + s.optString("hora")
            + " · " + statusTxt(s)
            + (s.optBoolean("pago") ? " · pago (" + s.optString("forma", "") + ")" : "");
        new AlertDialog.Builder(this)
            .setTitle(titulo)
            .setItems(opcoes.toArray(new String[0]), (d, i) -> {
                String op = opcoes.get(i);
                try {
                    if (op.startsWith("✅")) { s.put("status", "concluida"); salvar(); render(); toast("Sessão concluída."); }
                    else if (op.startsWith("🚫")) { s.put("status", "falta"); salvar(); render(); toast("Falta registrada."); }
                    else if (op.startsWith("❌")) { s.put("status", "cancelada"); salvar(); render(); toast("Sessão cancelada."); }
                    else if (op.startsWith("💰")) marcarPagamento(s);
                    else if (op.startsWith("📝")) formEvolucao(s);
                    else if (op.startsWith("✏️")) formSessao(s, 0);
                    else if (op.startsWith("🗑")) confirmarRemoverSessao(s);
                } catch (Exception ex) { toast("Algo deu errado 😅"); }
            })
            .setNegativeButton("Fechar", null)
            .show();
    }

    void marcarPagamento(final JSONObject s) {
        new AlertDialog.Builder(this)
            .setTitle("Forma de pagamento")
            .setItems(FORMAS, (d, i) -> {
                try {
                    s.put("pago", true);
                    s.put("forma", FORMAS[i]);
                    if (s.optString("status").equals("agendada"))
                        s.put("status", "concluida");
                    salvar(); render();
                    toast("Pagamento registrado ✅");
                } catch (Exception ex) { toast("Algo deu errado 😅"); }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    void confirmarRemoverSessao(final JSONObject s) {
        new AlertDialog.Builder(this)
            .setTitle("Remover esta sessão?")
            .setMessage("A sessão sai da agenda e do financeiro. Isso não pode ser desfeito.")
            .setPositiveButton("Remover", (d, w) -> {
                JSONArray novas = new JSONArray();
                for (int i = 0; i < sessoes.length(); i++) {
                    JSONObject x = sessoes.optJSONObject(i);
                    if (x != null && x.optLong("id") != s.optLong("id")) novas.put(x);
                }
                sessoes = novas;
                salvar(); render();
                toast("Sessão removida.");
            })
            .setNegativeButton("Voltar", null)
            .show();
    }

    void formEvolucao(final JSONObject s) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        form.addView(rotulo("Evolução / anotações da sessão"));
        final EditText campoEv = campo("Registro da sessão, temas trabalhados, combinados…",
            false, true);
        campoEv.setText(s.optString("evolucao", ""));
        form.addView(campoEv);
        new AlertDialog.Builder(this)
            .setTitle(nomePaciente(s.optLong("pacienteId")) + " · "
                + dataBr(s.optString("data")))
            .setView(form)
            .setPositiveButton("Salvar", (d, w) -> {
                try {
                    s.put("evolucao", campoEv.getText().toString().trim());
                    salvar(); render();
                    toast("Evolução salva ✅");
                } catch (Exception ex) { toast("Algo deu errado 😅"); }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    void formSessao(final JSONObject existente, long pacientePre) {
        final boolean editar = existente != null;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);

        form.addView(rotulo("Paciente"));
        final String[] nomes = new String[pacientes.length()];
        final long[] ids = new long[pacientes.length()];
        int selPaciente = 0;
        for (int i = 0; i < pacientes.length(); i++) {
            JSONObject p = pacientes.optJSONObject(i);
            nomes[i] = p.optString("nome");
            ids[i] = p.optLong("id");
            if (editar && ids[i] == existente.optLong("pacienteId")) selPaciente = i;
            if (!editar && pacientePre != 0 && ids[i] == pacientePre) selPaciente = i;
        }
        final Spinner spPaciente = spinner(nomes, nomes[selPaciente]);
        form.addView(spPaciente);

        final String[] dataSel = {editar ? existente.optString("data") : hojeStr()};
        final String[] horaSel = {editar ? existente.optString("hora") : "14:00"};
        form.addView(rotulo("Data e horário"));
        LinearLayout linhaDH = new LinearLayout(this);
        linhaDH.setOrientation(LinearLayout.HORIZONTAL);
        final Button btnData = botao(dataBr(dataSel[0]),
            Color.parseColor("#EEF2F4"), TEAL_DARK);
        btnData.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            try { c.setTime(FMT_DATA.parse(dataSel[0])); } catch (Exception ignored) {}
            new DatePickerDialog(this, (view, ano, mes, dia) -> {
                dataSel[0] = String.format(Locale.US, "%04d-%02d-%02d", ano, mes + 1, dia);
                btnData.setText(dataBr(dataSel[0]));
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)).show();
        });
        linhaDH.addView(btnData, peso());
        linhaDH.addView(espaco());
        final Button btnHora = botao(horaSel[0],
            Color.parseColor("#EEF2F4"), TEAL_DARK);
        btnHora.setOnClickListener(v -> {
            String[] p = horaSel[0].split(":");
            new TimePickerDialog(this, (view, h, m) -> {
                horaSel[0] = String.format(Locale.US, "%02d:%02d", h, m);
                btnHora.setText(horaSel[0]);
            }, Integer.parseInt(p[0]), Integer.parseInt(p[1]), true).show();
        });
        linhaDH.addView(btnHora, peso());
        form.addView(linhaDH);

        form.addView(rotulo("Duração (min)"));
        final EditText campoDur = campo("50", true, false);
        campoDur.setText(editar ? String.valueOf(existente.optInt("duracao", 50)) : "50");
        form.addView(campoDur);

        form.addView(rotulo("Tipo"));
        final Spinner spTipo = spinner(new String[]{"Presencial", "Online"},
            editar ? existente.optString("tipo", "Presencial") : "Presencial");
        form.addView(spTipo);

        final Spinner spRepete;
        if (!editar) {
            form.addView(rotulo("Repetir semanalmente"));
            spRepete = spinner(new String[]{"Não repetir (só esta)",
                "Semanal · 4 sessões", "Semanal · 8 sessões", "Semanal · 12 sessões"},
                "Não repetir (só esta)");
            form.addView(spRepete);
        } else spRepete = null;

        final CheckBox chkPago = new CheckBox(this);
        chkPago.setText("Sessão paga");
        chkPago.setTextColor(TEXT);
        chkPago.setChecked(editar && existente.optBoolean("pago"));
        form.addView(chkPago);
        final Spinner spForma = spinner(FORMAS,
            editar ? existente.optString("forma", "Pix") : "Pix");
        form.addView(spForma);

        form.addView(rotulo("Evolução / anotações da sessão"));
        final EditText campoEv = campo("Registro da sessão, temas trabalhados, combinados…",
            false, true);
        if (editar) campoEv.setText(existente.optString("evolucao", ""));
        form.addView(campoEv);

        new AlertDialog.Builder(this)
            .setTitle(editar ? "Editar sessão" : "Nova sessão")
            .setView(scroll)
            .setPositiveButton(editar ? "Salvar alterações" : "Agendar sessão", (d, w) -> {
                try {
                    long pid = ids[spPaciente.getSelectedItemPosition()];
                    JSONObject pac = buscarPaciente(pid);
                    double valor = pac == null ? 0 : pac.optDouble("valor");
                    int dur = 50;
                    try { dur = Integer.parseInt(campoDur.getText().toString().trim()); }
                    catch (Exception ignored) {}
                    if (editar) {
                        existente.put("pacienteId", pid);
                        existente.put("data", dataSel[0]);
                        existente.put("hora", horaSel[0]);
                        existente.put("duracao", dur);
                        existente.put("tipo", spTipo.getSelectedItem().toString());
                        existente.put("valor", valor);
                        existente.put("pago", chkPago.isChecked());
                        existente.put("forma", spForma.getSelectedItem().toString());
                        existente.put("evolucao", campoEv.getText().toString().trim());
                        salvar(); render();
                        toast("Sessão atualizada.");
                    } else {
                        int vezes = 1;
                        String rep = spRepete.getSelectedItem().toString();
                        if (rep.contains("4 sess")) vezes = 4;
                        else if (rep.contains("8 sess")) vezes = 8;
                        else if (rep.contains("12 sess")) vezes = 12;
                        Calendar c = Calendar.getInstance();
                        c.setTime(FMT_DATA.parse(dataSel[0]));
                        for (int i = 0; i < vezes; i++) {
                            JSONObject s = new JSONObject();
                            s.put("id", novoId() + i);
                            s.put("pacienteId", pid);
                            s.put("data", FMT_DATA.format(c.getTime()));
                            s.put("hora", horaSel[0]);
                            s.put("duracao", dur);
                            s.put("tipo", spTipo.getSelectedItem().toString());
                            s.put("status", "agendada");
                            s.put("valor", valor);
                            s.put("pago", i == 0 && chkPago.isChecked());
                            s.put("forma", spForma.getSelectedItem().toString());
                            s.put("evolucao", i == 0
                                ? campoEv.getText().toString().trim() : "");
                            sessoes.put(s);
                            c.add(Calendar.DAY_OF_YEAR, 7);
                        }
                        salvar(); render();
                        toast(vezes > 1 ? vezes + " sessões agendadas (semanal)."
                            : "Sessão agendada.");
                    }
                } catch (Exception ex) { toast("Informe a data e o horário da sessão."); }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    // ---------- Pacientes ----------
    void telaPacientes() {
        Button novo = botao("＋ Novo paciente", TEAL, Color.WHITE);
        novo.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        novo.setOnClickListener(v -> formPaciente(null));
        conteudo.addView(novo);
        View e = new View(this);
        e.setLayoutParams(new LinearLayout.LayoutParams(1, dp(12)));
        conteudo.addView(e);

        if (pacientes.length() == 0) {
            LinearLayout c = card();
            c.addView(texto("Nenhum paciente cadastrado ainda.", 15, TEXT, true));
            TextView t = texto("Toque em “Novo paciente” ou carregue os dados de "
                + "exemplo na aba Hoje para testar.", 14, MUTED, false);
            t.setPadding(0, dp(6), 0, 0);
            c.addView(t);
            conteudo.addView(c);
            return;
        }
        List<JSONObject> lista = new ArrayList<>();
        for (int i = 0; i < pacientes.length(); i++) lista.add(pacientes.optJSONObject(i));
        Collections.sort(lista, new Comparator<JSONObject>() {
            public int compare(JSONObject a, JSONObject b) {
                return a.optString("nome").compareToIgnoreCase(b.optString("nome"));
            }
        });
        for (final JSONObject p : lista) {
            LinearLayout c = card();
            LinearLayout linha = new LinearLayout(this);
            linha.setOrientation(LinearLayout.HORIZONTAL);
            linha.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout textos = new LinearLayout(this);
            textos.setOrientation(LinearLayout.VERTICAL);
            textos.addView(texto(p.optString("nome"), 16, TEXT, true));
            int feitas = 0;
            for (JSONObject s : listaSessoes())
                if (s.optLong("pacienteId") == p.optLong("id")
                        && s.optString("status").equals("concluida")) feitas++;
            textos.addView(texto(dinheiro(p.optDouble("valor")) + "/sessão · "
                + p.optString("frequencia", "Semanal") + " · " + feitas
                + (feitas == 1 ? " sessão realizada" : " sessões realizadas"),
                13, MUTED, false));
            linha.addView(textos, peso());
            linha.addView(texto("›", 22, MUTED, false));
            c.addView(linha);
            c.setOnClickListener(v -> fichaPaciente(p));
            conteudo.addView(c);
        }
    }

    void formPaciente(final JSONObject existente) {
        final boolean editar = existente != null;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);

        form.addView(rotulo("Nome"));
        final EditText campoNome = campo("Nome do paciente", false, false);
        if (editar) campoNome.setText(existente.optString("nome"));
        form.addView(campoNome);

        form.addView(rotulo("Telefone / WhatsApp"));
        final EditText campoTel = campo("(71) 99999-0000", false, false);
        campoTel.setInputType(InputType.TYPE_CLASS_PHONE);
        if (editar) campoTel.setText(existente.optString("telefone"));
        form.addView(campoTel);

        form.addView(rotulo("Valor da sessão (R$)"));
        final EditText campoValor = campo("180", true, false);
        if (editar) campoValor.setText(String.valueOf((int) existente.optDouble("valor")));
        form.addView(campoValor);

        form.addView(rotulo("Frequência das sessões"));
        final Spinner spFreq = spinner(
            new String[]{"Semanal", "Quinzenal", "Mensal", "Avulsa"},
            editar ? existente.optString("frequencia", "Semanal") : "Semanal");
        form.addView(spFreq);

        form.addView(rotulo("Anotações gerais"));
        final EditText campoAnot = campo("Demanda inicial, combinados, preferências…",
            false, true);
        if (editar) campoAnot.setText(existente.optString("anotacoes"));
        form.addView(campoAnot);

        new AlertDialog.Builder(this)
            .setTitle(editar ? "Editar paciente" : "Novo paciente")
            .setView(scroll)
            .setPositiveButton(editar ? "Salvar alterações" : "Cadastrar", (d, w) -> {
                String nome = campoNome.getText().toString().trim();
                if (nome.isEmpty()) { toast("Informe o nome do paciente."); return; }
                double valor = 0;
                try {
                    valor = Double.parseDouble(
                        campoValor.getText().toString().trim().replace(",", "."));
                } catch (Exception ignored) {}
                try {
                    JSONObject p = editar ? existente : new JSONObject();
                    if (!editar) p.put("id", novoId());
                    p.put("nome", nome);
                    p.put("telefone", campoTel.getText().toString().trim());
                    p.put("valor", valor);
                    p.put("frequencia", spFreq.getSelectedItem().toString());
                    p.put("anotacoes", campoAnot.getText().toString().trim());
                    if (!editar) pacientes.put(p);
                    salvar();
                    if (editar) fichaPaciente(p); else render();
                    toast(editar ? "Paciente atualizado." : "Paciente cadastrado ✅");
                } catch (Exception ex) { toast("Algo deu errado 😅"); }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    void fichaPaciente(final JSONObject p) {
        conteudo.removeAllViews();
        Button voltar = botao("‹ Voltar", Color.TRANSPARENT, TEAL_DARK);
        voltar.setOnClickListener(v -> { aba = "pacientes"; render(); });
        conteudo.addView(voltar);

        LinearLayout c = card();
        c.addView(texto(p.optString("nome"), 20, TEXT, true));
        String tel = p.optString("telefone");
        c.addView(texto((tel.isEmpty() ? "" : tel + " · ")
            + dinheiro(p.optDouble("valor")) + "/sessão · "
            + p.optString("frequencia", "Semanal"), 14, MUTED, false));
        String anot = p.optString("anotacoes");
        if (!anot.isEmpty()) {
            TextView t = texto(anot, 14, TEXT, false);
            t.setPadding(0, dp(10), 0, 0);
            c.addView(t);
        }
        LinearLayout botoes = new LinearLayout(this);
        botoes.setOrientation(LinearLayout.HORIZONTAL);
        botoes.setPadding(0, dp(12), 0, 0);
        Button agendar = botao("📅 Agendar sessão", TEAL, Color.WHITE);
        agendar.setOnClickListener(v -> formSessao(null, p.optLong("id")));
        botoes.addView(agendar, peso());
        botoes.addView(espaco());
        Button editarB = botao("✏️ Editar", Color.parseColor("#EEF2F4"), TEAL_DARK);
        editarB.setOnClickListener(v -> formPaciente(p));
        botoes.addView(editarB, peso());
        c.addView(botoes);
        conteudo.addView(c);

        LinearLayout hist = card();
        hist.addView(texto("Histórico e evolução", 16, TEXT, true));
        List<JSONObject> minhas = new ArrayList<>();
        for (JSONObject s : listaSessoes())
            if (s.optLong("pacienteId") == p.optLong("id")) minhas.add(s);
        Collections.reverse(minhas);
        if (minhas.isEmpty()) {
            TextView t = texto("Nenhuma sessão registrada ainda.", 14, MUTED, false);
            t.setPadding(0, dp(6), 0, 0);
            hist.addView(t);
        } else {
            for (final JSONObject s : minhas) {
                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setPadding(0, dp(10), 0, dp(10));
                item.addView(texto(dataBr(s.optString("data")) + " · "
                    + s.optString("hora") + " · " + statusTxt(s)
                    + (s.optBoolean("pago") ? " · pago" : ""), 14, TEXT, true));
                String ev = s.optString("evolucao");
                item.addView(texto(ev.isEmpty()
                    ? "Sem evolução registrada — toque para anotar." : ev,
                    13, ev.isEmpty() ? MUTED : TEXT, false));
                item.setOnClickListener(v -> acoesSessao(s));
                hist.addView(item);
            }
        }
        conteudo.addView(hist);

        Button apagar = botao("🗑 Apagar paciente", Color.TRANSPARENT, RED);
        apagar.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Apagar " + p.optString("nome") + "?")
            .setMessage("O paciente e todas as sessões dele saem do sistema. "
                + "Isso não pode ser desfeito.")
            .setPositiveButton("Apagar", (d, w) -> {
                JSONArray np = new JSONArray();
                for (int i = 0; i < pacientes.length(); i++) {
                    JSONObject x = pacientes.optJSONObject(i);
                    if (x != null && x.optLong("id") != p.optLong("id")) np.put(x);
                }
                pacientes = np;
                JSONArray ns = new JSONArray();
                for (int i = 0; i < sessoes.length(); i++) {
                    JSONObject x = sessoes.optJSONObject(i);
                    if (x != null && x.optLong("pacienteId") != p.optLong("id")) ns.put(x);
                }
                sessoes = ns;
                salvar();
                aba = "pacientes"; render();
                toast("Paciente apagado.");
            })
            .setNegativeButton("Voltar", null)
            .show());
        conteudo.addView(apagar);
    }

    // ---------- Financeiro ----------
    void telaFinanceiro() {
        String mes = hojeStr().substring(0, 7);
        double recebido = 0, aReceber = 0;
        List<JSONObject> pendencias = new ArrayList<>();
        for (JSONObject s : listaSessoes()) {
            if (s.optString("data").startsWith(mes)
                    && s.optBoolean("pago")
                    && !s.optString("status").equals("cancelada"))
                recebido += s.optDouble("valor");
            if (pendente(s)) { aReceber += s.optDouble("valor"); pendencias.add(s); }
        }

        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.addView(metricCard(dinheiro(recebido), "recebido no mês"), peso());
        linha.addView(espaco());
        linha.addView(metricCard(dinheiro(aReceber), "a receber"), peso());
        conteudo.addView(linha);

        // gráfico últimos 6 meses
        LinearLayout cg = card();
        cg.addView(texto("Recebido nos últimos 6 meses", 16, TEXT, true));
        double[] valores = new double[6];
        String[] rotulos = new String[6];
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -5);
        double maior = 1;
        for (int i = 0; i < 6; i++) {
            String chave = String.format(Locale.US, "%04d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
            rotulos[i] = MESES[cal.get(Calendar.MONTH)];
            for (JSONObject s : listaSessoes())
                if (s.optString("data").startsWith(chave) && s.optBoolean("pago")
                        && !s.optString("status").equals("cancelada"))
                    valores[i] += s.optDouble("valor");
            if (valores[i] > maior) maior = valores[i];
            cal.add(Calendar.MONTH, 1);
        }
        LinearLayout grafico = new LinearLayout(this);
        grafico.setOrientation(LinearLayout.HORIZONTAL);
        grafico.setGravity(Gravity.BOTTOM);
        grafico.setPadding(0, dp(14), 0, 0);
        for (int i = 0; i < 6; i++) {
            LinearLayout coluna = new LinearLayout(this);
            coluna.setOrientation(LinearLayout.VERTICAL);
            coluna.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            TextView v = texto(valores[i] > 0
                ? "R$ " + (int) valores[i] : "", 11, MUTED, false);
            v.setGravity(Gravity.CENTER);
            coluna.addView(v);
            View barra = new View(this);
            int altura = Math.max(dp(4), (int) (dp(110) * valores[i] / maior));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(30), altura);
            blp.setMargins(0, dp(4), 0, dp(6));
            barra.setLayoutParams(blp);
            barra.setBackground(fundo(i == 5 ? TEAL : Color.parseColor("#9FC6C1"), 6));
            coluna.addView(barra);
            TextView r = texto(rotulos[i], 12, MUTED, i == 5);
            r.setGravity(Gravity.CENTER);
            coluna.addView(r);
            grafico.addView(coluna, peso());
        }
        cg.addView(grafico);
        conteudo.addView(cg);

        LinearLayout cp = card();
        cp.addView(texto("A receber", 16, TEXT, true));
        if (pendencias.isEmpty()) {
            TextView t = texto("Nada pendente. 🎉", 14, MUTED, false);
            t.setPadding(0, dp(6), 0, 0);
            cp.addView(t);
        } else for (JSONObject s : pendencias) cp.addView(linhaSessao(s, true));
        conteudo.addView(cp);

        conteudo.addView(secaoConfig());
    }

    // ---------- config / backup / exemplos ----------
    LinearLayout secaoConfig() {
        LinearLayout c = card();
        c.addView(texto("Ajustes e backup", 16, TEXT, true));
        TextView aviso = texto("Os dados ficam salvos só neste aparelho. Exporte o "
            + "backup de tempos em tempos: se trocar de celular ou apagar o app, "
            + "é ele que traz tudo de volta.", 13, MUTED, false);
        aviso.setPadding(0, dp(6), 0, dp(10));
        c.addView(aviso);

        Button exportar = botao("⬆ Exportar backup", Color.parseColor("#EEF2F4"), TEAL_DARK);
        exportar.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "backup-consultorio.json");
            startActivityForResult(i, 10);
        });
        c.addView(exportar);

        Button importar = botao("⬇ Importar backup", Color.parseColor("#EEF2F4"), TEAL_DARK);
        importar.setLayoutParams(margemTopo());
        importar.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 11);
        });
        c.addView(importar);

        boolean achouExemplo = false;
        for (int i = 0; i < pacientes.length(); i++)
            if (pacientes.optJSONObject(i).optBoolean("demo")) achouExemplo = true;
        final boolean temExemplos = achouExemplo;
        Button exemplos = botao(temExemplos ? "🧹 Apagar dados de exemplo"
                : "Ver com dados de exemplo",
            Color.parseColor("#EEF2F4"), TEAL_DARK);
        exemplos.setLayoutParams(margemTopo());
        exemplos.setOnClickListener(v -> {
            if (temExemplos) apagarExemplos(); else carregarExemplos();
        });
        c.addView(exemplos);

        Button atualizar = botao("🆕 Verificar atualização",
            Color.parseColor("#EEF2F4"), TEAL_DARK);
        atualizar.setLayoutParams(margemTopo());
        atualizar.setOnClickListener(v -> checarAtualizacao(true));
        c.addView(atualizar);

        TextView versao = texto("Consultório v" + VERSAO_NOME, 12, MUTED, false);
        versao.setGravity(Gravity.CENTER);
        versao.setPadding(0, dp(12), 0, 0);
        c.addView(versao);
        return c;
    }

    LinearLayout.LayoutParams margemTopo() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), 0, 0);
        return lp;
    }

    @Override protected void onActivityResult(int req, int res, Intent dados) {
        super.onActivityResult(req, res, dados);
        if (res != RESULT_OK || dados == null || dados.getData() == null) return;
        Uri uri = dados.getData();
        try {
            if (req == 10) {
                JSONObject backup = new JSONObject();
                backup.put("app", "consultorio");
                backup.put("pacientes", pacientes);
                backup.put("sessoes", sessoes);
                OutputStream out = getContentResolver().openOutputStream(uri);
                out.write(backup.toString().getBytes("UTF-8"));
                out.close();
                toast("Backup exportado ✅");
            } else if (req == 11) {
                InputStream in = getContentResolver().openInputStream(uri);
                BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String linha;
                while ((linha = br.readLine()) != null) sb.append(linha);
                br.close();
                JSONObject backup = new JSONObject(sb.toString());
                if (!"consultorio".equals(backup.optString("app"))
                        || backup.optJSONArray("pacientes") == null
                        || backup.optJSONArray("sessoes") == null) {
                    toast("Esse arquivo não é um backup válido do sistema.");
                    return;
                }
                final JSONArray np = backup.getJSONArray("pacientes");
                final JSONArray ns = backup.getJSONArray("sessoes");
                new AlertDialog.Builder(this)
                    .setTitle("Importar backup?")
                    .setMessage("O backup tem " + np.length() + " paciente(s) e "
                        + ns.length() + " sessão(ões) e vai substituir os dados "
                        + "atuais deste aparelho. Isso não pode ser desfeito.")
                    .setPositiveButton("Importar", (d, w) -> {
                        pacientes = np;
                        sessoes = ns;
                        salvar(); render();
                        toast("Backup importado ✅");
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            }
        } catch (Exception e) {
            toast("Não consegui concluir. Tenta de novo 😅");
        }
    }

    void carregarExemplos() {
        try {
            String[][] demo = {
                {"Maria Silva", "(71) 99999-0001", "180", "Semanal",
                 "Ansiedade no trabalho. Combinado: sessões às terças."},
                {"João Santos", "(71) 99999-0002", "150", "Semanal",
                 "Processo iniciado após mudança de cidade."},
                {"Ana Costa", "(71) 99999-0003", "200", "Quinzenal",
                 "Pausou por viagem; retomar no próximo mês."}
            };
            long[] ids = new long[3];
            for (int i = 0; i < demo.length; i++) {
                JSONObject p = new JSONObject();
                ids[i] = novoId() + i;
                p.put("id", ids[i]);
                p.put("nome", demo[i][0]);
                p.put("telefone", demo[i][1]);
                p.put("valor", Double.parseDouble(demo[i][2]));
                p.put("frequencia", demo[i][3]);
                p.put("anotacoes", demo[i][4]);
                p.put("demo", true);
                pacientes.put(p);
            }
            // histórico p/ gráfico e financeiro + hoje e próximos dias
            Object[][] hist = {
                {0, -70, "14:00", "concluida", true},
                {1, -63, "15:00", "concluida", true},
                {0, -42, "14:00", "concluida", true},
                {2, -35, "10:00", "concluida", true},
                {1, -21, "15:00", "concluida", true},
                {0, -14, "14:00", "concluida", true},
                {0, -7, "14:00", "concluida", false},
                {1, -3, "15:00", "concluida", false},
                {0, 0, "14:00", "agendada", false},
                {1, 1, "15:00", "agendada", false},
                {2, 3, "10:00", "agendada", false},
                {0, 7, "14:00", "agendada", false}
            };
            for (int i = 0; i < hist.length; i++) {
                int pi = (Integer) hist[i][0];
                Calendar c = Calendar.getInstance();
                c.add(Calendar.DAY_OF_YEAR, (Integer) hist[i][1]);
                JSONObject s = new JSONObject();
                s.put("id", novoId() + 100 + i);
                s.put("pacienteId", ids[pi]);
                s.put("data", FMT_DATA.format(c.getTime()));
                s.put("hora", hist[i][2]);
                s.put("duracao", 50);
                s.put("tipo", pi == 1 ? "Online" : "Presencial");
                s.put("status", hist[i][3]);
                s.put("valor", Double.parseDouble(demo[pi][2]));
                s.put("pago", hist[i][4]);
                s.put("forma", "Pix");
                s.put("evolucao", i == 5
                    ? "Trabalhamos a rotina de sono e os gatilhos de ansiedade "
                      + "antes de reuniões." : "");
                s.put("demo", true);
                sessoes.put(s);
            }
            salvar(); render();
            toast("Dados de exemplo carregados 🙂");
        } catch (Exception e) { toast("Algo deu errado 😅"); }
    }

    void apagarExemplos() {
        JSONArray np = new JSONArray();
        for (int i = 0; i < pacientes.length(); i++) {
            JSONObject p = pacientes.optJSONObject(i);
            if (p != null && !p.optBoolean("demo")) np.put(p);
        }
        pacientes = np;
        JSONArray ns = new JSONArray();
        for (int i = 0; i < sessoes.length(); i++) {
            JSONObject s = sessoes.optJSONObject(i);
            if (s != null && !s.optBoolean("demo")) ns.put(s);
        }
        sessoes = ns;
        salvar(); render();
        toast("Exemplos apagados. Seus dados reais continuam aqui ✅");
    }

    // ---------- atualização pelo GitHub ----------
    void checarAtualizacao(final boolean manual) {
        ultimoCheckAuto = System.currentTimeMillis();
        new Thread(() -> {
            try {
                JSONObject v = new JSONObject(httpGet(
                    URL_VERSAO + "?t=" + System.currentTimeMillis()));
                final int nova = v.optInt("versionCode", 0);
                final String nomeV = v.optString("versionName", "");
                final String urlApk = v.optString("apk", "");
                final String notas = v.optString("notas", "");
                if (nova > VERSAO_ATUAL
                        && (manual || nova > prefs.getInt("updateIgnorada", 0))) {
                    runOnUiThread(() -> new AlertDialog.Builder(this)
                        .setTitle("🆕 Nova versão do Consultório!")
                        .setMessage("Versão " + nomeV + " disponível.\n" + notas
                            + "\n\nQuer atualizar agora?")
                        .setPositiveButton("Atualizar",
                            (d, w) -> baixarAtualizacao(urlApk))
                        .setNegativeButton("Depois", (d, w) ->
                            prefs.edit().putInt("updateIgnorada", nova).apply())
                        .show());
                } else if (manual) {
                    runOnUiThread(() -> toast("Você já está na versão mais nova ✅"));
                }
            } catch (Exception e) {
                if (manual) runOnUiThread(() ->
                    toast("Não consegui verificar. Confere a internet 😅"));
            }
        }).start();
    }

    String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("Accept", "application/vnd.github.raw");
        BufferedReader br = new BufferedReader(
            new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String linha;
        while ((linha = br.readLine()) != null) sb.append(linha);
        br.close();
        return sb.toString();
    }

    void baixarAtualizacao(String urlApk) {
        if (android.os.Build.VERSION.SDK_INT >= 26
                && !getPackageManager().canRequestPackageInstalls()) {
            toast("Permite o Consultório instalar atualizações e tenta de novo 🙏");
            startActivity(new Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName())));
            return;
        }
        try {
            android.app.DownloadManager dm =
                (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            android.app.DownloadManager.Request req =
                new android.app.DownloadManager.Request(Uri.parse(urlApk));
            req.setTitle("Consultório — atualização");
            req.setNotificationVisibility(android.app.DownloadManager.Request
                .VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(
                android.os.Environment.DIRECTORY_DOWNLOADS, "consultorio-update.apk");
            final long idDownload = dm.enqueue(req);
            toast("Baixando atualização... ⬇️ Toca na notificação quando terminar pra instalar.");
            android.content.BroadcastReceiver aoTerminar =
                new android.content.BroadcastReceiver() {
                    @Override public void onReceive(android.content.Context ctx,
                            Intent intent) {
                        long id = intent.getLongExtra(
                            android.app.DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                        if (id != idDownload) return;
                        Uri uri = dm.getUriForDownloadedFile(idDownload);
                        if (uri != null) {
                            Intent i = new Intent(Intent.ACTION_VIEW);
                            i.setDataAndType(uri,
                                "application/vnd.android.package-archive");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                        }
                        try { unregisterReceiver(this); } catch (Exception ignored) {}
                    }
                };
            if (android.os.Build.VERSION.SDK_INT >= 33)
                registerReceiver(aoTerminar, new android.content.IntentFilter(
                    android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                    android.content.Context.RECEIVER_EXPORTED);
            else
                registerReceiver(aoTerminar, new android.content.IntentFilter(
                    android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE));
        } catch (Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(urlApk)));
        }
    }
}
