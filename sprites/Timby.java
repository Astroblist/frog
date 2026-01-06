import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import javax.imageio.ImageIO;

public class Timby implements DisplayableSprite, MovableSprite {

	private static final double ACCCELERATION_Y = 1000;
	private static final int INITIAL_JUMP_VELOCITY = 600;
	private static final double MAX_VELOCITY_Y = 2000;

	private static Image image;	
	private double centerX = 16;
	private double centerY = 16;
	private double width = 32;
	private double height = 32;
	private boolean dispose = false;	

	private double velocityX = 0;
	private double velocityY = 0;  

	private boolean grounded;

	private int idleFrameCounter = 0;
	private int idleAnimationFrame = 0;
	private int jumpFrameCounter = 0;
	private int jumpAnimationFrameCounter = 0;
	private int jumpAnimationFrame = 0;
	private int lastDirection;
	private CollisionDetection collisionDetection;
	private VirtualSprite virtual = new VirtualSprite();



	public Timby() {
		this(0,0);
	}

	public Timby(double centerX, double centerY, double height, double width) {
		this(centerX, centerY);

		this.height = height;
		this.width = width;
	}

	public Timby(double centerX, double centerY) {



		collisionDetection = new CollisionDetection();

		collisionDetection.setBounceFactorY(0);
		collisionDetection.setBounceFactorX(0.35);


		this.centerX = centerX;
		this.centerY = centerY;

		if (image == null) {
			try {
				image = ImageIO.read(new File("res/sprites/frog_idle/frog_idle_right_0.png"));
			}
			catch (IOException e) {
				System.out.println(e.toString());
			}		
		}	
	}

	public Image getImage() {
		return image;
	}

	@Override
	public void setCenterX(double centerX) {
		this.centerX=centerX;
	}

	@Override
	public void setCenterY(double centerY) {
		this.centerY=centerY;
	}

	@Override
	public void setVelocityX(double pixelsPerSecond) {
	}

	@Override
	public void setVelocityY(double pixelsPerSecond) {
	}

	@Override
	public boolean getVisible() {
		return true;
	}

	@Override
	public double getMinX() {
		return centerX - (width / 2);
	}

	@Override
	public double getMaxX() {
		return centerX + (width / 2);
	}

	@Override
	public double getMinY() {
		return centerY - (height / 2);
	}

	@Override
	public double getMaxY() {
		return centerY + (height / 2);
	}

	@Override
	public double getHeight() {
		return height;
	}

	@Override
	public double getWidth() {
		return width;
	}

	@Override
	public double getCenterX() {
		return centerX;
	}

	@Override
	public double getCenterY() {
		return centerY;
	}

	@Override
	public boolean getDispose() {
		return dispose;
	}

	@Override
	public void setDispose(boolean dispose) {

		this.dispose=dispose;
	}



	@Override
	public void update(Universe universe, KeyboardInput keyboard, long actual_delta_time) {

		boolean onGround = isOnGround(universe); 
		int direction;

		this.grounded = onGround;

		if (AnimationFrame.getIsPaused() == false) {
			if (onGround) {

				this.velocityY = 0;
				this.velocityX = 0;

				if (keyboard.keyDown(39)) {
					changeImage(this.idleAnimationFrame);
					direction = 1;
					this.lastDirection = direction;
				} else if (keyboard.keyDown(37)) {
					changeImage(this.idleAnimationFrame);
					direction = 2;
					this.lastDirection = direction;
				} else {
					direction = 0;
				}

				if (idleFrameCounter >= 20) {
					this.idleAnimationFrame += 1;
					idleFrameCounter = 0;
					changeImage(this.idleAnimationFrame);
				} else {
					idleFrameCounter += 1;
				}
				if (keyboard.keyDown(38)) {	
					jumpFrameCounter += 1;
					if (jumpFrameCounter >= 20) {
						Jump(jumpFrameCounter, direction);
						onGround = false;
					}
				} else {
					Jump(jumpFrameCounter, direction);
					jumpFrameCounter = 0;
				}

			} else {
				if (this.velocityY < MAX_VELOCITY_Y)
					this.velocityY = this.velocityY + ACCCELERATION_Y * 0.001 * actual_delta_time;

				if (jumpAnimationFrameCounter >= 20) {
					this.jumpAnimationFrame += 1;
					jumpAnimationFrameCounter = 0;
					changeImage(this.jumpAnimationFrame);
				} else {
					jumpAnimationFrameCounter += 1;
				}
			}
		}

		//sprite will use 2D bounce calculation; note that this will include all sprites in the universe, not just BarrierSprites
		collisionDetection.calculate2DBounce(virtual, this, universe.getSprites(), velocityX, velocityY, actual_delta_time);
		this.centerX = virtual.getCenterX();
		this.centerY = virtual.getCenterY();
		this.velocityX = virtual.getVelocityX();
		this.velocityY = virtual.getVelocityY();			
	}

	public void Jump(long jumpFrameCounter, int direction) {

		if (jumpFrameCounter > 0 && jumpFrameCounter <= 10) {
			this.velocityY -= INITIAL_JUMP_VELOCITY / 4;
		} else if (jumpFrameCounter > 10 && jumpFrameCounter <= 17) {
			this.velocityY -= INITIAL_JUMP_VELOCITY / 1.5;
		} else if (jumpFrameCounter >= 17) {
			this.velocityY -= INITIAL_JUMP_VELOCITY;
		} else {
			this.velocityY = 0;
		}

		if (direction == 2 && this.velocityY != 0) {
			this.velocityX = (-150 - (jumpFrameCounter * 10));
		} else if (direction == 1 && this.velocityY != 0) {
			this.velocityX = (150 + (jumpFrameCounter * 10));
		} else {
			this.velocityX = 0;
		}
		this.jumpFrameCounter = 0;

	}



	private boolean isOnGround(Universe universe) {
		boolean onGround = false;
		for (DisplayableSprite sprite: universe.getSprites()) {
			boolean bottomColiding = this.getMaxY() >= (sprite.getMinY()) && this.getMaxY() <= sprite.getMinY();
			boolean withinRange = this.getMaxX() > sprite.getMinX() && this.getMinX() < sprite.getMaxX();
			if (bottomColiding && withinRange) {
				onGround = true;
				break;
			}
		}
		return onGround;
	}

	private boolean getIsAtExit() {

		if (this.centerX < 100 && this.centerY < 50) {
			return true;
		}
		else {

		}
		return false;
	}

	public void setJumpingAnimation(int frame) {
		this.jumpAnimationFrame = frame;
	}

	public void setIdleAnimation(int frame) {
		this.idleAnimationFrame  = frame;
	}

	public void changeImage(int frame) {

		if (grounded == true) {
			if (this.lastDirection == 2) {
				try {
					image = ImageIO.read(new File("res/sprites/frog_idle/frog_idle_left_" + frame % 2 + ".png")); 
				}
				catch (IOException e) {
					System.out.println(e.toString());
				}
			} else {
				try {
					image = ImageIO.read(new File("res/sprites/frog_idle/frog_idle_right_" + frame % 2 + ".png")); 
				}
				catch (IOException e) {
					System.out.println(e.toString());
				}
			}
		} else {
			if (frame > 3) {
				frame = 3;
				setJumpingAnimation(0);
			}
			if (this.lastDirection != 2) {
				try {
					image = ImageIO.read(new File("res/sprites/frog_jump_right/frog_jump_" + frame + ".png")); 
				}
				catch (IOException e) {
					System.out.println(e.toString());
				}
			} else {
				try {
					image = ImageIO.read(new File("res/sprites/frog_jump_left/frog_jump_left_" + frame + ".png")); 
				}
				catch (IOException e) {
					System.out.println(e.toString());
				}
			}
		}
	}
}
