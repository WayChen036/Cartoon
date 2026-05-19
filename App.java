import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CartoonStudioFrame frame = new CartoonStudioFrame();
            frame.setVisible(true);
        });
    }

    private static final class CartoonStudioFrame extends JFrame {
        private final ImagePanel originalPanel = new ImagePanel("Original Image");
        private final ImagePanel resultPanel = new ImagePanel("Cartoon Result");
        private final JLabel statusLabel = new JLabel("Open an image to start.");
        private final JButton openButton = createButton("Open Image");
        private final JButton applyButton = createButton("Apply Cartoon Filter");
        private final JButton saveButton = createButton("Save Output");
        private final JButton resetButton = createButton("Reset");

        private BufferedImage originalImage;
        private BufferedImage processedImage;

        private CartoonStudioFrame() {
            super("Traditional Cartoon Studio");
            setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            setMinimumSize(new Dimension(1180, 760));
            setLocationRelativeTo(null);
            setLayout(new BorderLayout());

            getContentPane().setBackground(new Color(18, 22, 31));

            add(buildHeader(), BorderLayout.NORTH);
            add(buildContent(), BorderLayout.CENTER);
            add(buildStatusBar(), BorderLayout.SOUTH);

            openButton.addActionListener(event -> openImage());
            applyButton.addActionListener(event -> applyFilter());
            saveButton.addActionListener(event -> saveImage());
            resetButton.addActionListener(event -> resetWorkspace());

            updateActionState();
        }

        private JComponent buildHeader() {
            JPanel header = new JPanel(new BorderLayout());
            header.setBorder(new EmptyBorder(18, 20, 16, 20));
            header.setBackground(new Color(18, 22, 31));

            JPanel titleBlock = new JPanel();
            titleBlock.setOpaque(false);
            titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));

            JLabel title = new JLabel("Traditional Cartoon Studio");
            title.setForeground(Color.WHITE);
            title.setFont(new Font("SansSerif", Font.BOLD, 28));

            JLabel subtitle = new JLabel("Pure image processing: blur, Sobel edges, adaptive thresholding, and color quantization.");
            subtitle.setForeground(new Color(188, 197, 214));
            subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));

            titleBlock.add(title);
            titleBlock.add(Box.createVerticalStrut(6));
            titleBlock.add(subtitle);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            buttons.setOpaque(false);
            buttons.add(openButton);
            buttons.add(applyButton);
            buttons.add(saveButton);
            buttons.add(resetButton);

            header.add(titleBlock, BorderLayout.WEST);
            header.add(buttons, BorderLayout.EAST);
            return header;
        }

        private JComponent buildContent() {
            JPanel content = new JPanel(new BorderLayout());
            content.setBorder(new EmptyBorder(0, 20, 20, 20));
            content.setBackground(new Color(18, 22, 31));

            JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, originalPanel, resultPanel);
            splitPane.setResizeWeight(0.5);
            splitPane.setDividerLocation(0.5);
            splitPane.setBorder(BorderFactory.createLineBorder(new Color(42, 50, 68), 1));
            splitPane.setBackground(new Color(24, 29, 40));

            content.add(splitPane, BorderLayout.CENTER);
            return content;
        }

        private JComponent buildStatusBar() {
            JPanel statusBar = new JPanel(new BorderLayout());
            statusBar.setBorder(new EmptyBorder(8, 20, 12, 20));
            statusBar.setBackground(new Color(22, 27, 38));

            statusLabel.setForeground(new Color(188, 197, 214));
            statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
            statusBar.add(statusLabel, BorderLayout.WEST);
            return statusBar;
        }

        private static JButton createButton(String text) {
            JButton button = new JButton(text);
            button.setFocusPainted(false);
            button.setForeground(Color.WHITE);
            button.setBackground(new Color(58, 91, 162));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(82, 120, 204)),
                    new EmptyBorder(10, 14, 10, 14)));
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return button;
        }

        private void openImage() {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Image files", "png", "jpg", "jpeg", "bmp", "gif"));
            int result = chooser.showOpenDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File selectedFile = chooser.getSelectedFile();
            try {
                originalImage = ImageLoader.load(selectedFile);
                processedImage = null;
                originalPanel.setImage(originalImage);
                resultPanel.setImage(null);
                setStatus("Loaded " + selectedFile.getName() + ". Apply the cartoon filter to generate the output.");
                updateActionState();
            } catch (IOException ex) {
                showError("Unable to load image", ex);
            }
        }

        private void applyFilter() {
            if (originalImage == null) {
                setStatus("Open an image first.");
                return;
            }

            setProcessingState(true);
            setStatus("Processing cartoon effect...");

            new SwingWorker<BufferedImage, Void>() {
                @Override
                protected BufferedImage doInBackground() {
                    return CartoonProcessor.cartoonize(originalImage);
                }

                @Override
                protected void done() {
                    try {
                        processedImage = get();
                        resultPanel.setImage(processedImage);
                        setStatus("Cartoon effect ready. You can save the output as a PNG file.");
                    } catch (InterruptedException | java.util.concurrent.ExecutionException ex) {
                        showError("Unable to process image", ex);
                    } finally {
                        setProcessingState(false);
                    }
                }
            }.execute();
        }

        private void saveImage() {
            if (processedImage == null) {
                setStatus("There is no processed image to save yet.");
                return;
            }

            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("cartoon_output.png"));
            chooser.setFileFilter(new FileNameExtensionFilter("PNG image", "png"));
            int result = chooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File target = ensurePngExtension(chooser.getSelectedFile());
            try {
                ImageIO.write(processedImage, "png", target);
                setStatus("Saved output to " + target.getName() + ".");
            } catch (IOException ex) {
                showError("Unable to save image", ex);
            }
        }

        private void resetWorkspace() {
            originalImage = null;
            processedImage = null;
            originalPanel.setImage(null);
            resultPanel.setImage(null);
            setStatus("Workspace cleared.");
            updateActionState();
        }

        private void updateActionState() {
            applyButton.setEnabled(originalImage != null);
            saveButton.setEnabled(processedImage != null);
            resetButton.setEnabled(originalImage != null || processedImage != null);
        }

        private void setProcessingState(boolean processing) {
            openButton.setEnabled(!processing);
            applyButton.setEnabled(!processing && originalImage != null);
            saveButton.setEnabled(!processing && processedImage != null);
            resetButton.setEnabled(!processing && (originalImage != null || processedImage != null));
        }

        private void setStatus(String message) {
            statusLabel.setText(message);
        }

        private void showError(String title, Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), title, JOptionPane.ERROR_MESSAGE);
            setStatus(title + ": " + ex.getMessage());
        }

        private static File ensurePngExtension(File file) {
            String name = file.getName().toLowerCase();
            if (name.endsWith(".png")) {
                return file;
            }
            File parent = file.getParentFile();
            if (parent == null) {
                return new File(file.getName() + ".png");
            }
            return new File(parent, file.getName() + ".png");
        }
    }

    private static final class ImagePanel extends JPanel {
        private final JLabel titleLabel;
        private BufferedImage image;

        private ImagePanel(String title) {
            setLayout(new BorderLayout());
            setBackground(new Color(24, 29, 40));
            setBorder(new EmptyBorder(16, 16, 16, 16));

            titleLabel = new JLabel(title, SwingConstants.CENTER);
            titleLabel.setOpaque(true);
            titleLabel.setBackground(new Color(31, 37, 51));
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
            titleLabel.setBorder(new EmptyBorder(10, 12, 10, 12));

            add(titleLabel, BorderLayout.NORTH);
            add(new ImageCanvas(), BorderLayout.CENTER);
        }

        private void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }

        private final class ImageCanvas extends JPanel {
            private ImageCanvas() {
                setBackground(new Color(18, 22, 31));
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D graphics = (Graphics2D) g.create();
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (image == null) {
                    graphics.setColor(new Color(170, 177, 191));
                    FontMetrics metrics = graphics.getFontMetrics();
                    String text = "Drop or open an image";
                    int x = Math.max(12, (getWidth() - metrics.stringWidth(text)) / 2);
                    int y = getHeight() / 2;
                    graphics.drawString(text, x, y);
                } else {
                    int availableWidth = getWidth();
                    int availableHeight = getHeight();
                    double scale = Math.min((double) availableWidth / image.getWidth(), (double) availableHeight / image.getHeight());
                    scale = Math.min(scale, 1.0);
                    int drawWidth = Math.max(1, (int) Math.round(image.getWidth() * scale));
                    int drawHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
                    int x = (availableWidth - drawWidth) / 2;
                    int y = (availableHeight - drawHeight) / 2;
                    graphics.drawImage(image, x, y, drawWidth, drawHeight, null);
                }

                graphics.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(500, 520);
            }
        }
    }

    private static final class ImageLoader {
        private static BufferedImage load(File file) throws IOException {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                throw new IOException("Unsupported image format: " + file.getName());
            }
            return toArgb(image);
        }
    }

    private static final class CartoonProcessor {
        private static BufferedImage cartoonize(BufferedImage source) {
            BufferedImage blurred = GaussianBlurFilter.apply(source);
            BufferedImage quantized = ColorQuantizer.quantize(blurred, 6);
            GrayImage gray = GrayConverter.toGray(blurred);
            EdgeMap edges = EdgeDetector.detect(gray);
            return CartoonRenderer.render(quantized, edges);
        }
    }

    private static final class GaussianBlurFilter {
        private static final int[][] KERNEL = {
                {1, 2, 1},
                {2, 4, 2},
                {1, 2, 1}
        };

        private static BufferedImage apply(BufferedImage source) {
            int width = source.getWidth();
            int height = source.getHeight();
            BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int red = 0;
                    int green = 0;
                    int blue = 0;
                    int alpha = 0;

                    for (int ky = -1; ky <= 1; ky++) {
                        int sampleY = clamp(y + ky, 0, height - 1);
                        for (int kx = -1; kx <= 1; kx++) {
                            int sampleX = clamp(x + kx, 0, width - 1);
                            int argb = source.getRGB(sampleX, sampleY);
                            int weight = KERNEL[ky + 1][kx + 1];
                            alpha += ((argb >>> 24) & 0xFF) * weight;
                            red += ((argb >>> 16) & 0xFF) * weight;
                            green += ((argb >>> 8) & 0xFF) * weight;
                            blue += (argb & 0xFF) * weight;
                        }
                    }

                    int blurred = ((alpha / 16) << 24)
                            | ((red / 16) << 16)
                            | ((green / 16) << 8)
                            | (blue / 16);
                    output.setRGB(x, y, blurred);
                }
            }

            return output;
        }
    }

    private static final class GrayConverter {
        private static GrayImage toGray(BufferedImage source) {
            int width = source.getWidth();
            int height = source.getHeight();
            int[][] values = new int[height][width];

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = source.getRGB(x, y);
                    int red = (argb >>> 16) & 0xFF;
                    int green = (argb >>> 8) & 0xFF;
                    int blue = argb & 0xFF;
                    values[y][x] = clamp((int) Math.round(0.299 * red + 0.587 * green + 0.114 * blue), 0, 255);
                }
            }

            return new GrayImage(values);
        }
    }

    private static final class EdgeDetector {
        private static EdgeMap detect(GrayImage grayImage) {
            int width = grayImage.width;
            int height = grayImage.height;
            int[][] magnitude = new int[height][width];
            int[][] source = grayImage.values;

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int gx = 0;
                    int gy = 0;

                    for (int ky = -1; ky <= 1; ky++) {
                        int sampleY = clamp(y + ky, 0, height - 1);
                        for (int kx = -1; kx <= 1; kx++) {
                            int sampleX = clamp(x + kx, 0, width - 1);
                            int intensity = source[sampleY][sampleX];
                            gx += intensity * SOBEL_X[ky + 1][kx + 1];
                            gy += intensity * SOBEL_Y[ky + 1][kx + 1];
                        }
                    }

                    magnitude[y][x] = clamp((int) Math.min(255, Math.round(Math.hypot(gx, gy))), 0, 255);
                }
            }

            boolean[][] edges = new boolean[height][width];
            int radius = 2;

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int sum = 0;
                    int count = 0;
                    for (int ny = y - radius; ny <= y + radius; ny++) {
                        int sampleY = clamp(ny, 0, height - 1);
                        for (int nx = x - radius; nx <= x + radius; nx++) {
                            int sampleX = clamp(nx, 0, width - 1);
                            sum += magnitude[sampleY][sampleX];
                            count++;
                        }
                    }

                    int localThreshold = (sum / count) + 18;
                    edges[y][x] = magnitude[y][x] >= localThreshold;
                }
            }

            return new EdgeMap(edges);
        }

        private static final int[][] SOBEL_X = {
                {-1, 0, 1},
                {-2, 0, 2},
                {-1, 0, 1}
        };

        private static final int[][] SOBEL_Y = {
                {-1, -2, -1},
                {0, 0, 0},
                {1, 2, 1}
        };
    }

    private static final class ColorQuantizer {
        private static BufferedImage quantize(BufferedImage source, int levelsPerChannel) {
            int width = source.getWidth();
            int height = source.getHeight();
            BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            int step = Math.max(1, 256 / levelsPerChannel);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = source.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xFF;
                    int red = quantizeChannel((argb >>> 16) & 0xFF, step);
                    int green = quantizeChannel((argb >>> 8) & 0xFF, step);
                    int blue = quantizeChannel(argb & 0xFF, step);
                    output.setRGB(x, y, (alpha << 24) | (red << 16) | (green << 8) | blue);
                }
            }

            return output;
        }

        private static int quantizeChannel(int value, int step) {
            int bucket = value / step;
            int centered = bucket * step + (step / 2);
            return clamp(centered, 0, 255);
        }
    }

    private static final class CartoonRenderer {
        private static BufferedImage render(BufferedImage quantized, EdgeMap edges) {
            int width = quantized.getWidth();
            int height = quantized.getHeight();
            BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (edges.edges[y][x]) {
                        output.setRGB(x, y, 0xFF000000);
                    } else {
                        output.setRGB(x, y, quantized.getRGB(x, y));
                    }
                }
            }

            return output;
        }
    }

    private static final class GrayImage {
        private final int[][] values;
        private final int width;
        private final int height;

        private GrayImage(int[][] values) {
            this.values = values;
            this.height = values.length;
            this.width = values.length == 0 ? 0 : values[0].length;
        }
    }

    private static final class EdgeMap {
        private final boolean[][] edges;

        private EdgeMap(boolean[][] edges) {
            this.edges = edges;
        }
    }

    private static BufferedImage toArgb(BufferedImage source) {
        if (source.getType() == BufferedImage.TYPE_INT_ARGB) {
            return source;
        }

        BufferedImage converted = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = converted.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return converted;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}