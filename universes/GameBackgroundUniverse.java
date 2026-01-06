import java.util.ArrayList;

public class GameBackgroundUniverse implements Universe {


	private boolean complete = false;	
	private Background background = null;
	private Background backgroundTwo = null;
	private ArrayList<Background> backgrounds = null;
	private DisplayableSprite player1 = null;
	private ArrayList<DisplayableSprite> sprites = new ArrayList<DisplayableSprite>();
	private double xCenter = 0;
	private double yCenter = 0;

	public GameBackgroundUniverse () {

		background = new GameBackground();
		ArrayList<DisplayableSprite> barriers = ((GameBackground)background).getBarriers();
		backgroundTwo = new StarBackground();
		backgrounds =new ArrayList<Background>();
		backgrounds.add(backgroundTwo);
		backgrounds.add(background);
		
		player1 = new Timby(GameBackground.TILE_HEIGHT * 2, GameBackground.TILE_WIDTH * 2);
		
		sprites.add(player1);
		sprites.addAll(barriers);
		sprites.add(new ExitSprite(xCenter, xCenter, xCenter, xCenter, false));
		
		MovableSprite movable = (MovableSprite)player1; 
		movable.setCenterX(700);
		movable.setCenterY(1100);
	}

	public double getScale() {
		return 1;
	}	
	
	public double getXCenter() {
		return this.xCenter;
	}

	public double getYCenter() {
		return this.yCenter;
	}
	
	public void setXCenter(double xCenter) {
		this.xCenter = xCenter;
	}

	public void setYCenter(double yCenter) {
		this.yCenter = yCenter;
	}
	
	public boolean isComplete() {
		return complete;
	}

	public void setComplete(boolean complete) {
		complete = true;
	}

	@Override
	public ArrayList<Background> getBackgrounds() {
		return backgrounds;
	}	
	public DisplayableSprite getPlayer1() {
		return player1;
	}

	public ArrayList<DisplayableSprite> getSprites() {
		return sprites;
	}
		
	public boolean centerOnPlayer() {
		return true;
	}		
	
	public void update(KeyboardInput keyboard, long actual_delta_time) {

		
		for (int i = 0; i < sprites.size(); i++) {
			DisplayableSprite sprite = sprites.get(i);
			sprite.update(this, keyboard, actual_delta_time);
    	} 
		
		if (player1 instanceof CollidingSprite) {
			if ( ((CollidingSprite)player1).getIsAtExit() ) {
				this.complete = true;
			}
		}
	}
	
	

	public String toString() {
		return "MappedUniverse";
	}	

}
