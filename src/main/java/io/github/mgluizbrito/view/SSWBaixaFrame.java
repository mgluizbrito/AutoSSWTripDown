package io.github.mgluizbrito.view;

import io.github.mgluizbrito.auto.SSWSession;
import io.github.mgluizbrito.model.Ctrc;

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

public class SSWBaixaFrame extends JFrame {

    // Componentes de Arquivo e Opções
    private JTextField txtCaminhoArquivo;
    private JButton btnSelecionarArquivo;
    private JCheckBox chkHeadless;
    private JSpinner spnDelay;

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
    int processedCtrcCounter = 0;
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

        JLabel subtitle = new JLabel("Selecione o arquivo exportado (.sswweb / .csv). Ao iniciar, faça o login no navegador que abrirá e a automação assume.");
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

        // Seleção do Arquivo .SSWWEB / CSV
        gbc.gridx = 0; gbc.gridy = 0;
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
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 3;
        chkHeadless = new JCheckBox("Executar em modo invisível (Headless)");
        chkHeadless.setSelected(false);
        chkHeadless.setOpaque(false);
        panel.add(chkHeadless, gbc);

        gbc.gridx = 3; gbc.gridwidth = 3;
        JPanel delayPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        delayPanel.setOpaque(false);
        delayPanel.add(new JLabel("Pausa entre baixas (seg):"));
        spnDelay = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
        spnDelay.setValue(0);
        delayPanel.add(spnDelay);
        panel.add(delayPanel, gbc);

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
        this.processedCtrcCounter = 0;

        boolean isHeadless = chkHeadless.isSelected();
        int delay = (Integer) spnDelay.getValue();
        int ctrcListSize = ctrcList.size();
        progressBar.setMaximum(ctrcListSize);
        progressBar.setValue(0);

        new Thread(() -> {
            SSWSession ssw = null;

            try {
                for (int i = 0; i < ctrcListSize; i++) {
                    if (isCancelled) break;

                    Ctrc ctrc = ctrcList.get(i);
                    int tableLine = i;
                    int totalProcessed = i + 1;

                    SwingUtilities.invokeLater(() -> {
                        log("Dando baixa no CTRC: " + ctrc.fullCTRC() + " (" + totalProcessed + "/" + ctrcListSize + ")");
                        tableModel.setValueAt("Processando...", tableLine, 4);
                    });

                    try {
                        if (ssw == null) ssw = openSession(isHeadless, delay);

                        String warning = ssw.downCtrc(ctrc);

                        if (warning != null) {
                            SwingUtilities.invokeLater(() -> {
                                tableModel.setValueAt("Ignorado (já baixado)", tableLine, 4);
                                progressBar.setValue(totalProcessed);
                                log("[AVISO] CTRC " + ctrc.fullCTRC() + " ignorado: " + warning);
                            });
                        } else {
                            SwingUtilities.invokeLater(() -> {
                                tableModel.setValueAt("Baixado ✓", tableLine, 4);
                                progressBar.setValue(totalProcessed);
                            });
                        }
                    } catch (Exception e) {
                        SwingUtilities.invokeLater(() -> {
                            tableModel.setValueAt("ERRO ✖", tableLine, 4);
                            progressBar.setValue(totalProcessed);
                            log("[ERRO] Falha no CTRC " + ctrc.fullCTRC() + ": " + e.getMessage());
                        });

                        if (ssw != null) {
                            ssw.close();
                            ssw = null;
                        }

                        if (isCancelled) break;

                        SwingUtilities.invokeLater(() ->
                                log("[AVISO] Navegador fechado. Abrindo nova sessão do SSW. Faça o login novamente para continuar do CTRC " + ctrc.fullCTRC() + "."));

                        try {
                            ssw = openSession(isHeadless, delay);
                        } catch (Exception loginError) {
                            SwingUtilities.invokeLater(() -> {
                                log("[ERRO] Não foi possível retomar a sessão: " + loginError.getMessage());
                                JOptionPane.showMessageDialog(SSWBaixaFrame.this,
                                        "Não foi possível retomar a sessão do SSW: " + loginError.getMessage(),
                                        "ERRO", JOptionPane.ERROR_MESSAGE);
                            });
                            break;
                        }

                        SwingUtilities.invokeLater(() -> {
                            tableModel.setValueAt("Pendente", tableLine, 4);
                            log("[AVISO] Login concluído. Retomando a partir do CTRC " + ctrc.fullCTRC() + ".");
                        });

                        i--;
                        continue;
                    }

                    processedCtrcCounter = totalProcessed;
                }
            } finally {
                if (ssw != null) ssw.close();

                SwingUtilities.invokeLater(() -> {
                    btnIniciar.setEnabled(true);
                    btnCancelar.setEnabled(false);
                    btnSelecionarArquivo.setEnabled(true);

                    if (isCancelled) log("[AVISO] Processo cancelado pelo usuário.");
                    else log("[CONCLUÍDO] Fila de processos finalizada.");
                });
            }
        }, "ssw-worker").start();
    }

    private SSWSession openSession(boolean isHeadless, int delay) throws Exception {
        SSWSession ssw = new SSWSession(isHeadless, delay);
        try {
            ssw.initSSW(null, mensagem -> SwingUtilities.invokeLater(() -> log(mensagem)));
            return ssw;
        } catch (Exception e) {
            ssw.close();
            throw e;
        }
    }

    private void cancelarAutomacao() {
        this.log("[AVISO] Solicitação de cancelamento enviada... Aguardando o CTRC atual finalizar.");
        this.isCancelled = true;

        btnIniciar.setEnabled(false);
        btnCancelar.setEnabled(false);
    }

}