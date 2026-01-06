import javax.swing.*;
import java.awt.*;
import java.awt.Dialog.ModalityType;
import java.util.ArrayList;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.MouseMotionAdapter;


public class AnimationFrame extends JFrame {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	final public static int FRAMES_PER_SECOND = 60;
	final public static int SCREEN_HEIGHT = 600;
	final public static int SCREEN_WIDTH = 800;

	private TitleFrame titleFrame = null;

	private int screenCenterX = SCREEN_WIDTH / 2;
	private int screenCenterY = SCREEN_HEIGHT / 2;

	private double scale = 1;
	//point in universe on which the screen will center
	private double logicalCenterX = 0;		
	private double logicalCenterY = 0;

	private JPanel panel = null;
	private JButton btnPauseRun;
	private JLabel lblTop;
	private JLabel lblBottom;
	private JLabel lblPause;

	private static boolean stop = false;

	private long current_time = 0;								//MILLISECONDS
	private long next_refresh_time = 0;							//MILLISECONDS
	private long last_refresh_time = 0;
	private long minimum_delta_time = 1000 / FRAMES_PER_SECOND;	//MILLISECONDS
	private long actual_delta_time = 0;							//MILLISECONDS
	private long elapsed_time = 0;
	private static boolean isPaused = false;

	private KeyboardInput keyboard = new KeyboardInput();
	private Universe universe = null;

	//local (and direct references to various objects in universe ... should reduce lag by avoiding dynamic lookup
	private Animation animation = null;
	private DisplayableSprite player1 = null;
	private ArrayList<DisplayableSprite> sprites = null;
	private ArrayList<Background> backgrounds = null;
	private Background background = null;
	boolean centreOnPlayer = false;
	int universeLevel = 0;

	public AnimationFrame(Animation animation)
	{
		super("");
		this.setFocusable(true);
		this.setSize(SCREEN_WIDTH + 20, SCREEN_HEIGHT + 36);
		this.animation = animation;

		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				this_windowClosing(e);
			}
		}); 

		getContentPane().addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				thisContentPane_mousePressed(e);
			}
			@Override
			public void mouseReleased(MouseEvent e) {
				thisContentPane_mouseReleased(e);
			}
			@Override
			public void mouseExited(MouseEvent e) {
				contentPane_mouseExited(e);
			}
		});

		this.animation = animation;
		this.setVisible(false);		
		this.setFocusable(true);
		this.setSize(SCREEN_WIDTH + 20, SCREEN_HEIGHT + 36);

		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				this_windowClosing(e);
			}
		});

		this.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent arg0) {
				keyboard.keyPressed(arg0);
			}
			@Override
			public void keyReleased(KeyEvent arg0) {
				keyboard.keyReleased(arg0);
			}
		});
		getContentPane().addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				contentPane_mouseMoved(e);
			}
			@Override
			public void mouseDragged(MouseEvent e) {
				contentPane_mouseMoved(e);
			}
		});

		Container cp = getContentPane();
		cp.setBackground(Color.BLACK);
		cp.setLayout(null);

		panel = new DrawPanel();
		panel.setLayout(null);
		panel.setSize(SCREEN_WIDTH, SCREEN_HEIGHT);
		panel.repaint();
		getContentPane().add(panel, BorderLayout.CENTER);


		lblTop = new JLabel("Time: ");
		lblTop.setForeground(Color.WHITE);
		lblTop.setFont(new Font("Consolas", Font.BOLD, 20));
		lblTop.setBounds(16, 22, SCREEN_WIDTH - 16, 30);
		getContentPane().add(lblTop);
		getContentPane().setComponentZOrder(lblTop, 0);

		setResizable(false);
	}

	public void start()
	{
		Thread thread = new Thread()
		{
			public void run()
			{
				animationLoop();
				System.out.println("run() complete");
			}
		};

		//start the animation loop so that it can initialize at the same time as the title screen being visible
		//as it runs on a separate thread, it will execute asynchronously
		thread.start();

		//create a title frame
		titleFrame = new TitleFrame();
		//center on the parent
		titleFrame.setLocationRelativeTo(this);
		//display title screen
		//set the modality to APPLICATION_MODAL
		titleFrame.setModalityType(ModalityType.APPLICATION_MODAL);
		//by setting the dialog to visible, the application will start running the dialog
		titleFrame.setVisible(true);

		//when title screen has been closed, execution will resume here.
		titleFrame.dispose();
		this.setVisible(true); 

		System.out.println("main() complete"); 

	}	
	private void animationLoop() {

		universe = animation.getNextUniverse();
		universeLevel++;

		while (stop == false && universe != null) {

			sprites = universe.getSprites();
			player1 = universe.getPlayer1();
			backgrounds = universe.getBackgrounds();
			centreOnPlayer = universe.centerOnPlayer();
			this.scale = universe.getScale();
			this.logicalCenterX = universe.getXCenter();
			this.logicalCenterY = universe.getYCenter();

			// main game loop
			while (stop == false && universe.isComplete() == false) {

				//adapted from http://www.java-gaming.org/index.php?topic=24220.0
				last_refresh_time = System.currentTimeMillis();
				next_refresh_time = current_time + minimum_delta_time;

				//sleep until the next refresh time
				while (current_time < next_refresh_time)
				{
					//allow other threads (i.e. the Swing thread) to do its work
					Thread.yield();

					try {
						Thread.sleep(1);
					}
					catch(Exception e) {    					
					} 

					//track current time
					current_time = System.currentTimeMillis();
				}

				//read input
				keyboard.poll();
				handleKeyboardInput();

				//UPDATE STATE
                  universe.update(keyboard, actual_delta_time);
                  updateTime();
                 

				//align animation frame with logical universe
				if (player1 != null && centreOnPlayer) {
					this.logicalCenterX = player1.getCenterX();
				}
				else {
					updateControls();
					this.logicalCenterX = universe.getXCenter();
                    this.logicalCenterY = universe.getYCenter();
				}
				//REFRESH
				updateControls();
				this.repaint();
			}

			universe = animation.getNextUniverse();
			keyboard.poll();

		}

		System.out.println("animation complete");
		AudioPlayer.setStopAll(true);
		dispose();	

	}

	private void updateControls() {

		this.lblTop.setText(String.format("Time: %9.3f;", elapsed_time / 1000.0));
		/*		this.lblBottom.setText(Integer.toString(universeLevel));
		if (universe != null) {
			this.lblBottom.setText(universe.toString()); 
		} */

	}

	private void updateTime() {

		current_time = System.currentTimeMillis();
		actual_delta_time = (isPaused ? 0 : current_time - last_refresh_time);
		last_refresh_time = current_time;
		elapsed_time += actual_delta_time;

	}

	/*
	protected void btnPauseRun_mouseClicked(MouseEvent arg0) { 
		if (isPaused) {
			isPaused = false;
			this.btnPauseRun.setText("||");
		}
		else {
			isPaused = true;
			this.btnPauseRun.setText(">");
		}
	}
	 */
	private void handleKeyboardInput() {
		/*
		if (keyboard.keyDown(80) && ! isPaused) {
			btnPauseRun_mouseClicked(null);	
		}
		if (keyboard.keyDown(79) && isPaused ) {
			btnPauseRun_mouseClicked(null);
		}
		/*if (keyboard.keyDown(112)) {
			scale *= 1.01;
		}
		if (keyboard.keyDown(113)) {
			scale /= 1.01;
		}

		if (keyboard.keyDown(65)) {
			screenCenterX -= 1;
		}
		if (keyboard.keyDown(68)) {
			screenCenterX += 1;
		}
		if (keyboard.keyDown(83)) {
			screenCenterY -= 1;
		}
		if (keyboard.keyDown(88)) {
			screenCenterY += 1;
		} */

		if (keyboard.keyDownOnce(27)) {
			if (isPaused == false) {
				isPaused = true;

				lblPause = new JLabel("Paused");
				lblPause.setForeground(Color.WHITE);
				lblPause.setFont(new Font ("Stencil", Font.BOLD, 48));
				lblPause.setBounds(100, 450, 200, 100);
				getContentPane().add(lblPause);
				getContentPane().setComponentZOrder(lblPause, 0);
			}
			else  {
				isPaused = false;
				getContentPane().remove(lblPause);
			}
		}

	}

	class DrawPanel extends JPanel {

		public void paintComponent(Graphics g)
		{	
			if (universe == null) {
				return;
			}

			if (player1 != null && centreOnPlayer) {
				logicalCenterX = player1.getCenterX();
				logicalCenterY = player1.getCenterY();     
			}

			if (backgrounds != null) {
				for (Background background: backgrounds) {
					paintBackground(g, background);
				}
			}

			if (sprites != null) {
				for (DisplayableSprite activeSprite : sprites) {
					DisplayableSprite sprite = activeSprite;
					if (sprite.getVisible()) {
						if (sprite.getImage() != null) {
							g.drawImage(sprite.getImage(), translateToScreenX(sprite.getMinX()), translateToScreenY(sprite.getMinY()), scaleLogicalX(sprite.getWidth()), scaleLogicalY(sprite.getHeight()), null);
						}
						else {
							g.setColor(Color.BLUE);
							g.fillRect(translateToScreenX(sprite.getMinX()), translateToScreenY(sprite.getMinY()), scaleLogicalX(sprite.getWidth()), scaleLogicalY(sprite.getHeight()));
						}
					}
				}				
			}
		}
	}

	private void paintBackground(Graphics g, Background background) {

	    if (g == null || background == null) {
	        return;
	    }

	    // Size of each tile in pixels in the logical universe
	    int tileSize = 16; // your fixed tile size

	    // Calculate the top-left corner of the visible area in logical coordinates
	    double logicalLeft = logicalCenterX - (screenCenterX / scale) - background.getShiftX();
	    double logicalTop  = logicalCenterY - (screenCenterY / scale) - background.getShiftY();

	    // Calculate starting row and column based on logical coordinates
	    int startCol = background.getCol((int) logicalLeft);
	    int startRow = background.getRow((int) logicalTop);

	    if (startCol < 0) startCol = 0;
	    if (startRow < 0) startRow = 0;

	    // Loop through rows to fill the screen vertically
	    for (int row = startRow; ; row++) {
	        boolean rowHasTile = false;

	        // Loop through columns to fill the screen horizontally
	        for (int col = startCol; ; col++) {

	            Tile tile = background.getTile(col, row);
	            if (tile == null || tile.getImage() == null) {
	                continue; // skip empty tiles
	            }

	            rowHasTile = true;

	            // Convert logical position to screen position
	            int drawX = translateToScreenX(tile.getMinX() + background.getShiftX());
	            int drawY = translateToScreenY(tile.getMinY() + background.getShiftY());

	            // Draw the image at its natural size (16x16), scaled
	            int imgWidth  = scaleLogicalX(tileSize);
	            int imgHeight = scaleLogicalY(tileSize);

	            // Clamp to screen bounds
	            if (drawX + imgWidth > SCREEN_WIDTH)  imgWidth  = SCREEN_WIDTH - drawX;
	            if (drawY + imgHeight > SCREEN_HEIGHT) imgHeight = SCREEN_HEIGHT - drawY;
	            if (drawX < 0) { imgWidth += drawX; drawX = 0; }
	            if (drawY < 0) { imgHeight += drawY; drawY = 0; }

	            if (imgWidth > 0 && imgHeight > 0) {
	                g.drawImage(tile.getImage(), drawX, drawY, imgWidth, imgHeight, null);
	            }

	            // Stop this row if we passed the right edge
	            if (drawX + imgWidth >= SCREEN_WIDTH || tile.isOutOfBounds()) {
	                break;
	            }
	        }

	        // Stop drawing if no tiles in this row or bottom edge reached
	        if (!rowHasTile) break;

	        Tile lastTile = background.getTile(startCol, row);
	        if (lastTile == null) break;

	        int bottomY = translateToScreenY(lastTile.getMinY() + background.getShiftY() + tileSize);
	        if (bottomY >= SCREEN_HEIGHT || lastTile.isOutOfBounds()) break;
	    }
	}

		

	public static boolean getIsPaused() {
		return isPaused;
	}

	public void setIsPaused(boolean isPaused) {
		this.isPaused = isPaused;
	}

	private int translateToScreenX(double logicalX) {
		return screenCenterX + scaleLogicalX(logicalX - logicalCenterX);
	}		
	private int scaleLogicalX(double logicalX) {
		return (int) Math.round(scale * logicalX);
	}
	private int translateToScreenY(double logicalY) {
		return screenCenterY + scaleLogicalY(logicalY - logicalCenterY);
	}		
	private int scaleLogicalY(double logicalY) {
		return (int) Math.round(scale * logicalY);
	}

	private double translateToLogicalX(int screenX) {
		int offset = screenX - screenCenterX;
		return offset / scale;
	}
	private double translateToLogicalY(int screenY) {
		int offset = screenY - screenCenterY;
		return offset / scale;			
	}

	protected void contentPane_mouseMoved(MouseEvent e) {
		Point point = this.getContentPane().getMousePosition();
		if (point != null) {
			MouseInput.screenX = point.x;                
			MouseInput.screenY = point.y;
			MouseInput.logicalX = translateToLogicalX(MouseInput.screenX);
			MouseInput.logicalX = translateToLogicalX(MouseInput.screenX);
			MouseInput.logicalY = translateToLogicalY(MouseInput.screenY);
			MouseInput.logicalY = translateToLogicalY(MouseInput.screenY);
		}
		else {
			MouseInput.screenX = -1;                
			MouseInput.logicalX = Double.NaN;
		}
	}

	protected void thisContentPane_mousePressed(MouseEvent e) {
		if (e.getButton() == MouseEvent.BUTTON1) {
			MouseInput.leftButtonDown = true;
		} else if (e.getButton() == MouseEvent.BUTTON3) {
			MouseInput.rightButtonDown = true;
		} else {
			System.out.println(e.getButton());
			//DO NOTHING
		}
	}
	protected void thisContentPane_mouseReleased(MouseEvent e) {
		if (e.getButton() == MouseEvent.BUTTON1) {
			MouseInput.leftButtonDown = false;
		} else if (e.getButton() == MouseEvent.BUTTON3) {
			MouseInput.rightButtonDown = false;
		} else {
			//DO NOTHING
		}
	}

	protected void this_windowClosing(WindowEvent e) {
		System.out.println("windowClosing()");
		stop = true;
		dispose();	
	}
	protected void contentPane_mouseExited(MouseEvent e) {
		contentPane_mouseMoved(e);
	}
}
