package io.github.mgluizbrito.view;

import io.github.mgluizbrito.auto.SSWSession;
import io.github.mgluizbrito.model.Ctrc;
import io.github.mgluizbrito.model.CtrcResult;
import io.github.mgluizbrito.model.CtrcStatus;
import io.github.mgluizbrito.model.User;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class SSWBaixaFrame extends JFrame {

    // Componentes de Autenticação
    private JTextField txtDominio;
    private JTextField txtCpf;
    private JTextField txtUsuario;
    private JPasswordField txtSenha;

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
    private JButton btnExportar;

    private final List<Ctrc> ctrcList = new ArrayList<>();
    private final List<CtrcResult> executionResults = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger processedCtrcCounter = new AtomicInteger(0);
    private ExecutorService threadPool;
    private volatile boolean isCancelled = false;

    public SSWBaixaFrame() {
        setTitle("Automação SSW - Baixa de Entregas (v1.1 Resiliente)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 760);
        setLocationRelativeTo(null);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        initUI();
    }

    private void initUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(new Color(245, 247, 250));

        mainPanel.add(createHeaderPanel(), BorderLayout.NORTH);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);

        centerPanel.add(createConfigPanel());
        centerPanel.add(Box.createVerticalStrut(10));
        centerPanel.add(createTablePanel());
        centerPanel.add(Box.createVerticalStrut(10));
        centerPanel.add(createLogPanel());

        mainPanel.add(centerPanel, BorderLayout.CENTER);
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

        // Domínio
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.0;
        panel.add(new JLabel("Domínio:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.15;
        txtDominio = new JTextField("DLG");
        panel.add(txtDominio, gbc);

        // CPF
        gbc.gridx = 2; gbc.weightx = 0.0;
        panel.add(new JLabel("CPF:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        txtCpf = new JTextField();
        panel.add(txtCpf, gbc);

        // Usuário
        gbc.gridx = 4; gbc.weightx = 0.0;
        panel.add(new JLabel("Usuário:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.25;
        txtUsuario = new JTextField();
        panel.add(txtUsuario, gbc);

        // Senha
        gbc.gridx = 6; gbc.weightx = 0.0;
        panel.add(new JLabel("Senha:"), gbc);
        gbc.gridx = 7; gbc.weightx = 0.25;
        txtSenha = new JPasswordField();
        panel.add(txtSenha, gbc);

        // Seleção do Arquivo
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        panel.add(new JLabel("Arquivo SSW:"), gbc);

        gbc.gridx = 1; gbc.gridwidth = 6; gbc.weightx = 0.85;
        txtCaminhoArquivo = new JTextField();
        txtCaminhoArquivo.setEditable(false);
        panel.add(txtCaminhoArquivo, gbc);

        gbc.gridx = 7; gbc.gridwidth = 1; gbc.weightx = 0.15;
        btnSelecionarArquivo = new JButton("Procurar...");
        btnSelecionarArquivo.addActionListener(e -> escolherArquivo());
        panel.add(btnSelecionarArquivo, gbc);

        // Opções Adicionais
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3;
        chkHeadless = new JCheckBox("Executar em modo invisível (Headless)");
        chkHeadless.setSelected(false);
        chkHeadless.setOpaque(false);
        panel.add(chkHeadless, gbc);

        gbc.gridx = 3; gbc.gridwidth = 3;
        JPanel delayPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        delayPanel.setOpaque(false);
        delayPanel.add(new JLabel("Pausa entre baixas (seg):"));
        spnDelay = new JSpinner(new SpinnerNumberModel(3, 0, 10, 1));
        delayPanel.add(spnDelay);
        panel.add(delayPanel, gbc);

        gbc.gridx = 6; gbc.gridwidth = 2;
        JPanel threadsNumber = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        threadsNumber.setOpaque(false);
        threadsNumber.add(new JLabel("Threads/Workers:"));
        spnThreadsNumber = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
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
                return false;
            }
        };

        tableCtrcs = new JTable(tableModel);
        tableCtrcs.setRowHeight(24);
        tableCtrcs.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tableCtrcs.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        // Aplicar renderizador customizado de status
        tableCtrcs.getColumnModel().getColumn(4).setCellRenderer(new StatusTableCellRenderer());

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

        JPanel progressPanel = new JPanel(new BorderLayout(5, 5));
        progressPanel.setOpaque(false);

        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(300, 25));

        lblStatusStats = new JLabel("Aguardando arquivo para iniciar...");
        lblStatusStats.setFont(new Font("Segoe UI", Font.BOLD, 11));

        progressPanel.add(progressBar, BorderLayout.CENTER);
        progressPanel.add(lblStatusStats, BorderLayout.SOUTH);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsPanel.setOpaque(false);

        btnExportar = new JButton("Exportar Relatório");
        btnExportar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnExportar.setEnabled(false);
        btnExportar.addActionListener(e -> exportarRelatorio());

        btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnCancelar.setEnabled(false);
        btnCancelar.addActionListener(e -> cancelarAutomacao());

        btnIniciar = new JButton("Iniciar Automação");
        btnIniciar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnIniciar.setBackground(new Color(16, 185, 129));
        btnIniciar.setForeground(Color.WHITE);
        btnIniciar.setFocusPainted(false);
        btnIniciar.addActionListener(e -> iniciarAutomacao());

        buttonsPanel.add(btnExportar);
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
        tableModel.setRowCount(0);
        ctrcList.clear();
        executionResults.clear();
        btnExportar.setEnabled(false);

        int contador = 0;
        List<String> linhas = lerLinhasComFallback(file);

        for (String linha : linhas) {
            if (linha == null || linha.isBlank()) continue;
            String[] campos = linha.split(";");
            if (campos.length > 5 && campos[0].trim().equals("2")) {
                String fullCtrc = campos[1].trim();
                String ctrcUnit = fullCtrc.length() >= 3 ? fullCtrc.substring(0, 3) : "";
                String ctrcNumber = fullCtrc.length() > 3 ? fullCtrc.substring(3).replace("-", "") : "";
                String operation = campos[3].contains("SHPX") ? "SHOPEE" : "AMAZON";
                String sender = campos[3].trim();
                String city = campos.length > 6 ? campos[6].trim() : "";

                ctrcList.add(new Ctrc(fullCtrc, ctrcUnit, ctrcNumber, sender, operation, operation, operation, city));
                tableModel.addRow(new Object[]{fullCtrc, operation, sender, city, CtrcStatus.PENDENTE.getDescription()});
                contador++;
            }
        }

        log("Arquivo lido com sucesso. " + contador + " CTRCs carregados no sistema.");
        lblStatusStats.setText("Itens a processar: " + contador);
        txtConsoleLog.setText("");
        progressBar.setMaximum(contador);
        progressBar.setValue(0);
    }

    private List<String> lerLinhasComFallback(File file) {
        List<String> linhas = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String l;
            while ((l = reader.readLine()) != null) linhas.add(l);
        } catch (Exception e) {
            linhas.clear();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.ISO_8859_1))) {
                String l;
                while ((l = reader.readLine()) != null) linhas.add(l);
            } catch (Exception ex) {
                log("[ERRO] Falha ao ler arquivo: " + ex.getMessage());
            }
        }
        return linhas;
    }

    private void log(String mensagem) {
        txtConsoleLog.append("[" + java.time.LocalTime.now().toString().substring(0, 8) + "] " + mensagem + "\n");
        txtConsoleLog.setCaretPosition(txtConsoleLog.getDocument().getLength());
    }

    private void iniciarAutomacao() {
        String dominio = txtDominio.getText().trim();
        if (dominio.isEmpty()) dominio = "DLG";

        if (txtUsuario.getText().trim().isEmpty() || new String(txtSenha.getPassword()).isEmpty()) {
            JOptionPane.showMessageDialog(this, "Informe o Usuário e a Senha para logar no SSW.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (tableModel.getRowCount() == 0 || ctrcList.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecione um arquivo .sswweb válido antes de iniciar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        btnIniciar.setEnabled(false);
        btnCancelar.setEnabled(true);
        btnSelecionarArquivo.setEnabled(false);
        btnExportar.setEnabled(false);

        this.isCancelled = false;
        this.processedCtrcCounter.set(0);
        this.executionResults.clear();

        boolean isHeadless = chkHeadless.isSelected();
        int delay = (Integer) spnDelay.getValue();
        int threadCount = (Integer) spnThreadsNumber.getValue();
        int ctrcListSize = ctrcList.size();

        progressBar.setMaximum(ctrcListSize);
        progressBar.setValue(0);

        User user = new User(dominio, txtCpf.getText().trim(), txtUsuario.getText().trim(), new String(txtSenha.getPassword()));
        BlockingQueue<Ctrc> ctrcBlockingQueue = new LinkedBlockingQueue<>(ctrcList);
        threadPool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        log("Iniciando automação SSW com " + threadCount + " worker(s) (Modo Headless: " + isHeadless + ", Domínio: " + dominio + ")...");

        for (int i = 0; i < threadCount; i++) {
            final int workerId = i + 1;
            threadPool.submit(() -> {
                SSWSession ssw = null;
                try {
                    ssw = new SSWSession(isHeadless, delay, user);
                    log("Worker #" + workerId + ": Logado e pronto no SSW.");

                    Ctrc ctrc;
                    while (!isCancelled && (ctrc = ctrcBlockingQueue.poll()) != null) {
                        final Ctrc currentCtrc = ctrc;
                        final int rowLine = ctrcList.indexOf(currentCtrc);
                        final int currentProgress = processedCtrcCounter.incrementAndGet();

                        SwingUtilities.invokeLater(() -> {
                            log("Worker #" + workerId + " -> Processando CTRC: " + currentCtrc.fullCTRC() + " (" + currentProgress + "/" + ctrcListSize + ")");
                            if (rowLine != -1) tableModel.setValueAt(CtrcStatus.PROCESSANDO.getDescription(), rowLine, 4);
                        });

                        CtrcResult result;
                        try {
                            result = ssw.downCtrc(currentCtrc);
                        } catch (Exception e) {
                            result = CtrcResult.error(currentCtrc, "Erro inesperado: " + e.getMessage());
                        }

                        executionResults.add(result);
                        final CtrcResult finalResult = result;

                        SwingUtilities.invokeLater(() -> {
                            if (rowLine != -1) {
                                if (finalResult.status() == CtrcStatus.BAIXADO) {
                                    tableModel.setValueAt(CtrcStatus.BAIXADO.getDescription(), rowLine, 4);
                                } else {
                                    tableModel.setValueAt("Erro: " + finalResult.message(), rowLine, 4);
                                }
                            }
                            progressBar.setValue(currentProgress);
                        });
                    }
                } catch (Exception e) {
                    log("[ERRO Worker #" + workerId + "] " + e.getMessage());
                } finally {
                    if (ssw != null) {
                        ssw.close();
                    }
                    latch.countDown();
                }
            });
        }

        new Thread(() -> {
            try {
                latch.await();
            } catch (InterruptedException ignored) {}

            if (isCancelled) {
                Ctrc unhandled;
                while ((unhandled = ctrcBlockingQueue.poll()) != null) {
                    final Ctrc currentCtrc = unhandled;
                    final int rowLine = ctrcList.indexOf(currentCtrc);
                    executionResults.add(CtrcResult.cancelled(currentCtrc));
                    SwingUtilities.invokeLater(() -> {
                        if (rowLine != -1) tableModel.setValueAt(CtrcStatus.CANCELADO.getDescription(), rowLine, 4);
                    });
                }
            }

            threadPool.shutdown();

            SwingUtilities.invokeLater(() -> {
                btnIniciar.setEnabled(true);
                btnCancelar.setEnabled(false);
                btnSelecionarArquivo.setEnabled(true);
                btnExportar.setEnabled(!executionResults.isEmpty());

                long sucessos = executionResults.stream().filter(r -> r.status() == CtrcStatus.BAIXADO).count();
                long erros = executionResults.stream().filter(r -> r.status() == CtrcStatus.ERRO).count();
                long cancelados = executionResults.stream().filter(r -> r.status() == CtrcStatus.CANCELADO).count();

                String resSummary = String.format("Processamento concluído! Sucesso: %d | Erros: %d | Cancelados: %d", sucessos, erros, cancelados);
                log(resSummary);
                lblStatusStats.setText(resSummary);

                if (!isCancelled) {
                    JOptionPane.showMessageDialog(SSWBaixaFrame.this, resSummary, "Automação Concluída", JOptionPane.INFORMATION_MESSAGE);
                }
            });
        }).start();
    }

    private void cancelarAutomacao() {
        log("[AVISO] Solicitação de cancelamento recebida. Interrompendo workers...");
        this.isCancelled = true;

        if (threadPool != null && !threadPool.isShutdown()) {
            threadPool.shutdownNow();
        }

        btnIniciar.setEnabled(false);
        btnCancelar.setEnabled(false);
    }

    private void exportarRelatorio() {
        if (executionResults.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Não há resultados para exportar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Salvar Relatório de Execução");
        fileChooser.setSelectedFile(new File("relatorio_baixa_ssw_" + System.currentTimeMillis() + ".csv"));

        int choice = fileChooser.showSaveDialog(this);
        if (choice == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
                writer.println("CTRC;Operacao;Remetente;Cidade;Status;Mensagem");
                for (CtrcResult result : executionResults) {
                    writer.println(String.format("%s;%s;%s;%s;%s;%s",
                            result.ctrc().fullCTRC(),
                            result.ctrc().receivedBy(),
                            result.ctrc().senderTradeName(),
                            result.ctrc().city(),
                            result.status().getDescription(),
                            result.message().replace(";", ",")
                    ));
                }
                log("Relatório exportado com sucesso para: " + file.getAbsolutePath());
                JOptionPane.showMessageDialog(this, "Relatório salvo com sucesso!", "Exportação", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Erro ao exportar relatório: " + e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
                log("[ERRO] Falha ao exportar relatório: " + e.getMessage());
            }
        }
    }
}