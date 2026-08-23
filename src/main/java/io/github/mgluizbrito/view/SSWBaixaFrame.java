package io.github.mgluizbrito.view;

import io.github.mgluizbrito.auto.SSWSession;
import io.github.mgluizbrito.model.Ctrc;
import io.github.mgluizbrito.model.User;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public class SSWBaixaFrame extends JFrame {

    // Componentes de Autenticação
    private JTextField txtCpf;
    private JTextField txtUsuario;
    private JTextField txtSenha;

    // Componentes de Arquivo e Opções
    private JTextField txtCaminhoArquivo;
    private JButton btnSelecionarArquivo;
    private JCheckBox chkHeadless;
    private JSpinner spnDelay;
    private JSpinner spnThreadsNumber;

    // Componentes de Monitoramento
    private JTable tableCtrcs;
    private DefaultTableModel tableModel;
    private JProgressBar progressBar;
    private JTextArea txtConsoleLog;
    private JLabel lblStatusStats;

    // Botões de Ação
    private JButton btnIniciar;
    private JButton btnCancelar;

    private List<Ctrc> ctrcList = new ArrayList<Ctrc>();
    AtomicInteger processedCtrcCounter = new  AtomicInteger(0);
    ExecutorService threadPool;
    volatile boolean isCancelled = false;

    public SSWBaixaFrame() {
        // Configuração da Janela Principal
        setTitle("Automação SSW - Baixa de Entregas (v1.0)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 720);
        setLocationRelativeTo(null);

        // Aplica o visual nativo do sistema operacional (Windows/Linux)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        initUI();
    }

    private void initUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(new Color(245, 247, 250));

        // 1. Cabeçalho
        mainPanel.add(createHeaderPanel(), BorderLayout.NORTH);

        // 2. Painel Central (Configurações + Tabela + Log)
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);

        centerPanel.add(createConfigPanel());
        centerPanel.add(Box.createVerticalStrut(10));
        centerPanel.add(createTablePanel());
        centerPanel.add(Box.createVerticalStrut(10));
        centerPanel.add(createLogPanel());

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // 3. Rodapé (Barra de Progresso e Botões)
        mainPanel.add(createFooterPanel(), BorderLayout.SOUTH);

        setContentPane(mainPanel);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JLabel title = new JLabel("Módulo de Baixa Automática de Viagens - SSW");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(30, 41, 59));

        JLabel subtitle = new JLabel("Selecione o arquivo exportado (.sswweb / .csv) e informe suas credenciais para iniciar.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(100, 116, 139));

        panel.add(title, BorderLayout.NORTH);
        panel.add(subtitle, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createConfigPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), " Parâmetros da Execução ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 12), new Color(30, 41, 59)));
        panel.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // CPF
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("CPF:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.1;
        txtCpf = new JTextField();
        panel.add(txtCpf, gbc);

        // Usuário
        gbc.gridx = 2; gbc.weightx = 0.0;
        panel.add(new JLabel("Usuário:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.3;
        txtUsuario = new JTextField();
        panel.add(txtUsuario, gbc);

        // Senha
        gbc.gridx = 4; gbc.weightx = 0.0;
        panel.add(new JLabel("Senha:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.3;
        txtSenha = new JPasswordField();
        panel.add(txtSenha, gbc);

        // Seleção do Arquivo .SSWWEB / CSV
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        panel.add(new JLabel("Arquivo SSW:"), gbc);

        gbc.gridx = 1; gbc.gridwidth = 4; gbc.weightx = 0.8;
        txtCaminhoArquivo = new JTextField();
        txtCaminhoArquivo.setEditable(false);
        panel.add(txtCaminhoArquivo, gbc);

        gbc.gridx = 5; gbc.gridwidth = 1; gbc.weightx = 0.2;
        btnSelecionarArquivo = new JButton("Procurar...");
        btnSelecionarArquivo.addActionListener(_ -> escolherArquivo());
        panel.add(btnSelecionarArquivo, gbc);

        // Opções Adicionais (Headless & Delay)
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3;
        chkHeadless = new JCheckBox("Executar em modo invisível (Headless)");
        chkHeadless.setSelected(false);
        chkHeadless.setOpaque(false);
        panel.add(chkHeadless, gbc);

        gbc.gridx = 3; gbc.gridwidth = 3;
        JPanel delayPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        delayPanel.setOpaque(false);
        delayPanel.add(new JLabel("Pausa entre baixas (seg):"));
        spnDelay = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
        spnDelay.setValue(3);
        delayPanel.add(spnDelay);
        panel.add(delayPanel, gbc);

        gbc.gridx = 4; gbc.gridwidth = 4;
        JPanel threadsNumber = new  JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        threadsNumber.setOpaque(false);
        threadsNumber.add(new JLabel("Número de Threads/Workers: "));
        spnThreadsNumber = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
        threadsNumber.add(spnThreadsNumber);
        panel.add(threadsNumber, gbc);

        return panel;
    }

    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), " CTRCs Identificados no Arquivo ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 12), new Color(30, 41, 59)));
        panel.setOpaque(false);

        String[] columns = {"CTRC", "Operação", "Cliente / Remetente", "Cidade/UF", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Desabilita edição direta nas células
            }
        };

        tableCtrcs = new JTable(tableModel);
        tableCtrcs.setRowHeight(22);
        tableCtrcs.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tableCtrcs.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        JScrollPane scrollPane = new JScrollPane(tableCtrcs);
        scrollPane.setPreferredSize(new Dimension(800, 170));
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), " Console de Logs da Automação ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 12), new Color(30, 41, 59)));
        panel.setOpaque(false);

        txtConsoleLog = new JTextArea();
        txtConsoleLog.setEditable(false);
        txtConsoleLog.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtConsoleLog.setBackground(new Color(30, 30, 30));
        txtConsoleLog.setForeground(new Color(220, 220, 220));

        JScrollPane scrollPane = new JScrollPane(txtConsoleLog);
        scrollPane.setPreferredSize(new Dimension(800, 110));
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createFooterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setOpaque(false);

        // Barra de progresso + contador de status
        JPanel progressPanel = new JPanel(new BorderLayout(5, 5));
        progressPanel.setOpaque(false);

        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(300, 25));

        lblStatusStats = new JLabel("Aguardando arquivo para iniciar...");
        lblStatusStats.setFont(new Font("Segoe UI", Font.BOLD, 11));

        progressPanel.add(progressBar, BorderLayout.CENTER);
        progressPanel.add(lblStatusStats, BorderLayout.SOUTH);

        // Botões de Ação
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsPanel.setOpaque(false);

        btnIniciar = new JButton("Iniciar Automação");
        btnIniciar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnIniciar.setBackground(new Color(16, 185, 129));
        btnIniciar.setForeground(Color.WHITE);
        btnIniciar.setFocusPainted(false);
        btnIniciar.addActionListener(_ -> iniciarAutomacao());

        btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnCancelar.setEnabled(false);
        btnCancelar.addActionListener(_ -> cancelarAutomacao());

        buttonsPanel.add(btnCancelar);
        buttonsPanel.add(btnIniciar);

        panel.add(progressPanel, BorderLayout.CENTER);
        panel.add(buttonsPanel, BorderLayout.EAST);

        return panel;
    }

    private void escolherArquivo() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Selecione o arquivo exportado do SSW");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Arquivos SSW (*.sswweb, *.csv, *.txt)", "sswweb", "csv", "txt"));

        int userSelection = fileChooser.showOpenDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File arquivo = fileChooser.getSelectedFile();
            txtCaminhoArquivo.setText(arquivo.getAbsolutePath());
            carregarDadosArquivo(arquivo);
        }
    }

    private void carregarDadosArquivo(File file) {
        tableModel.setRowCount(0); // Limpa tabela
        int contador = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String linha;
            while ((linha = reader.readLine()) != null) {
                String[] campos = linha.split(";");
                // No CSV exportado pelo SSW, as linhas com viagens/CTRC começam com '2;'
                if (campos.length > 5 && campos[0].trim().equals("2")) {
                    String fullCtrc = campos[1].trim();
                    String ctrcUnit = fullCtrc.substring(0, 3);
                    String ctrcNumber = fullCtrc.substring(3).replace("-", "");
                    String operation = campos[3].contains("SHPX") ? "SHOPEE" : "AMAZON";
                    String sender = campos[3].trim();
                    String city = campos[6].trim();

                    ctrcList.add(new Ctrc(fullCtrc, ctrcUnit, ctrcNumber, sender, operation, operation, operation, city));
                    tableModel.addRow(new Object[]{fullCtrc, operation, sender, city, "Pendente"});
                    contador++;
                }
            }
            txtConsoleLog.setText("");
            log("Arquivo lido. " + contador + " CTRCs carregados no sistema.");
            lblStatusStats.setText("Itens a processar: " + contador);

            progressBar.setMaximum(100);
            progressBar.setValue(0);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao ler o arquivo: " + e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            log("[ERRO] Falha na leitura do arquivo: " + e.getMessage());
        }
    }

    private void log(String mensagem) {
        txtConsoleLog.append("[" + java.time.LocalTime.now().toString().substring(0, 8) + "] " + mensagem + "\n");
        txtConsoleLog.setCaretPosition(txtConsoleLog.getDocument().getLength());
    }

    private void iniciarAutomacao() {
        if (txtUsuario.getText().trim().isEmpty() || txtSenha.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Informe o Usuário e a Senha para logar no SSW.", "Aviso", JOptionPane.WARNING_MESSAGE);
            log("[Aviso] Informe o Usuário e a Senha para logar no SSW.");
            return;
        }

        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Selecione um arquivo .sswweb válido antes de iniciar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            log("[Aviso] Selecione um arquivo .sswweb válido antes de iniciar.");
            return;
        }

        this.log("Iniciando automação SSW (Modo Headless: " + chkHeadless.isSelected() + ")...");
        btnIniciar.setEnabled(false);
        btnCancelar.setEnabled(true);
        btnSelecionarArquivo.setEnabled(false);
        this.isCancelled = false;

        boolean isHeadless = chkHeadless.isSelected();
        int delay = (Integer) spnDelay.getValue();
        int ctrcListSize = ctrcList.size();
        progressBar.setMaximum(ctrcListSize);
        User user = new User(txtCpf.getText(), txtUsuario.getText(), txtSenha.getText());

        BlockingQueue<Ctrc> ctrcBlockingQueue = new LinkedBlockingQueue<>(ctrcList);
        int threadsNumber = (Integer) spnThreadsNumber.getValue();
        threadPool = Executors.newFixedThreadPool(threadsNumber);
        CountDownLatch countDownLatch = new CountDownLatch(threadsNumber);

        new Thread(() -> {
            try {
                IntStream.range(0, threadsNumber).forEach(_ -> threadPool.submit(() -> {
                    SSWSession ssw = null;

                    try {
                        Ctrc ctrc;
                        while (!isCancelled && (ctrc = ctrcBlockingQueue.poll()) != null) {
                            if (ssw == null) ssw = new SSWSession(isHeadless, delay, user);
                            int actualCtrcTableLine = ctrcList.indexOf(ctrc);
                            int totalProcessed = processedCtrcCounter.incrementAndGet();

                            Ctrc finalCtrc = ctrc;
                            SwingUtilities.invokeLater(() -> {
                                SSWBaixaFrame.this.log("Dando baixa no CTRC: " + finalCtrc.fullCTRC() + " (" + (totalProcessed) + "/" + ctrcListSize + ")");
                                if (actualCtrcTableLine != -1) tableModel.setValueAt("Processando...", actualCtrcTableLine, 4);
                            });

                            try {
                                ssw.downCtrc(ctrc);

                                SwingUtilities.invokeLater(() -> {
                                    if (actualCtrcTableLine != -1) tableModel.setValueAt("Baixado ✓", actualCtrcTableLine, 4);
                                    progressBar.setValue(totalProcessed);
                                });
                            } catch (Exception e) {
                                SwingUtilities.invokeLater(() -> {
                                    if (actualCtrcTableLine != -1) tableModel.setValueAt("ERRO ✖", actualCtrcTableLine, 4);
                                    progressBar.setValue(totalProcessed);
                                    SSWBaixaFrame.this.log("[ERRO] Falha no CTRC " + finalCtrc.fullCTRC() + ". Reiniciando navegador.");
                                });

                                if (ssw != null) ssw.close();
                                ssw = null;
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }));

            } catch (Exception e) {
                JOptionPane.showMessageDialog(SSWBaixaFrame.this, "Erro SSW: " + e.getMessage(), "ERRO", JOptionPane.ERROR_MESSAGE);
                throw new RuntimeException(e);
            }
        }).start();

        new Thread(() -> {
            try {
                countDownLatch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            SwingUtilities.invokeLater(() -> {
                btnIniciar.setEnabled(true);
                btnCancelar.setEnabled(false);
                btnSelecionarArquivo.setEnabled(true);
                ctrcList = new ArrayList<>(ctrcBlockingQueue);

                if (isCancelled) log("[AVISO] Processo cancelado pelo usuário.");
                else log("[CONCLUÍDO] Fila de processos finalizada.");

                if (threadPool != null && !threadPool.isTerminated()) threadPool.shutdown();
            });
        }).start();
    }

    private void cancelarAutomacao() {
        this.log("[AVISO] Solicitação de cancelamento enviada... Aguardando threads finalizarem.");
        this.isCancelled = true;

        if (threadPool != null && !threadPool.isTerminated()) threadPool.shutdownNow();

        btnIniciar.setEnabled(false);
        btnCancelar.setEnabled(true);
    }

}