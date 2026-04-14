package Gui;
import java.awt.*;
import javax.swing.*;



public class TrackerGui extends JFrame {
    private volatile boolean started = false;
    public boolean isStarted() { return started; }
    public TrackerGui() {


        initComponents();
        button1.addActionListener(e -> {
            started = true;
            button1.setEnabled(false);
            button1.setText("Running...");
            if (startListener != null) {
                startListener.onStart();
            }
            setVisible(false);
            dispose();
        });
    }

    private void initComponents() {
        label1 = new JLabel();
        textField1 = new JTextField();
        label2 = new JLabel();
        checkBox1 = new JCheckBox();
        label3 = new JLabel();
        checkBox2 = new JCheckBox();
        label4 = new JLabel();
        checkBox3 = new JCheckBox();
        label5 = new JLabel();
        comboBox1 = new JComboBox<>();
        button1 = new JButton();

        var contentPane = getContentPane();
        contentPane.setLayout(null);

        label1.setText("Select world: ");
        contentPane.add(label1);
        label1.setBounds(15, 15, 100, 35);
        contentPane.add(textField1);
        textField1.setBounds(105, 23, 75, textField1.getPreferredSize().height);

        label2.setText("Auto hop:");
        contentPane.add(label2);
        label2.setBounds(15, 60, 100, 35);
        contentPane.add(checkBox1);
        checkBox1.setBounds(new Rectangle(new Point(105, 65), checkBox1.getPreferredSize()));

        label3.setText("Auto walk");
        contentPane.add(label3);
        label3.setBounds(15, 105, 100, 35);
        contentPane.add(checkBox2);
        checkBox2.setBounds(105, 110, 28, 24);

        label4.setText("Track self:");
        contentPane.add(label4);
        label4.setBounds(15, 150, 100, 35);
        contentPane.add(checkBox3);
        checkBox3.setBounds(105, 155, 28, 24);

        label5.setText("Select Area:");
        contentPane.add(label5);
        label5.setBounds(15, 195, 100, 35);

        comboBox1.setModel(new DefaultComboBoxModel<>(new String[] {
                "Wilderness ditch",
                "Grand Exchange",
                "Lumbridge",
                "Falador",
                "Edgeville",
                "Ferox Enclave",
                "None"
        }));
        contentPane.add(comboBox1);
        comboBox1.setBounds(new Rectangle(new Point(105, 204), comboBox1.getPreferredSize()));

        button1.setText("Start");
        contentPane.add(button1);
        button1.setBounds(new Rectangle(new Point(295, 260), button1.getPreferredSize()));

        {
            Dimension preferredSize = new Dimension();
            for(int i = 0; i < contentPane.getComponentCount(); i++) {
                Rectangle bounds = contentPane.getComponent(i).getBounds();
                preferredSize.width = Math.max(bounds.x + bounds.width, preferredSize.width);
                preferredSize.height = Math.max(bounds.y + bounds.height, preferredSize.height);
            }
            Insets insets = contentPane.getInsets();
            preferredSize.width += insets.right;
            preferredSize.height += insets.bottom;
            contentPane.setMinimumSize(preferredSize);
            contentPane.setPreferredSize(preferredSize);
        }
        pack();
        setLocationRelativeTo(getOwner());
    }

    private JLabel label1;
    private JTextField textField1;
    private JLabel label2;
    private JCheckBox checkBox1;
    private JLabel label3;
    private JCheckBox checkBox2;
    private JLabel label4;
    private JCheckBox checkBox3;
    private JLabel label5;
    private JComboBox<String> comboBox1;
    private JButton button1;

    private static TrackerGui instance;
    public static TrackerGui getInstance() {
        return instance;
    }

    public static void createInstance() {
        instance = new TrackerGui();
    }

    public boolean isAutoHop()      { return checkBox1.isSelected(); }
    public boolean isAutoWalk()     { return checkBox2.isSelected(); }
    public boolean isTrackSelf()    { return checkBox3.isSelected(); }
    public String getSelectedArea() { return (String) comboBox1.getSelectedItem(); }
    public int getWorld() {
        try { return Integer.parseInt(textField1.getText().trim()); }
        catch (NumberFormatException e) { return -1; }
    }
    public JButton getStartButton() { return button1; }

    public interface OnStartListener {
        void onStart();
    }

    private OnStartListener startListener;

    public void setOnStartListener(OnStartListener listener) {
        this.startListener = listener;
    }
}