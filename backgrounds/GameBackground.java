import java.util.ArrayList;

import javax.imageio.ImageIO;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import java.awt.image.BufferedImage;





public class GameBackground implements Background {

	public static final int TILE_HEIGHT = 16;
	public static final int TILE_WIDTH = 16;

	//private Image mapSprite;
	private int maxCols = 0;
	private int maxRows = 0;

	private int[][] groundLayer;
	private int[][] collisionLayer;

	private BufferedImage tileset;
	private int tilesetCols;
	private int firstGid;

	private final Map<Integer, BufferedImage> tileCache =
	        new HashMap<Integer, BufferedImage>();

	
	public GameBackground() {
	    loadTMX("res/map/GameMap.tmx");
	}

	private void loadTMX(String tmxPath) {
	    try {
	        File tmxFile = new File(tmxPath);

	        Document tmxDoc = DocumentBuilderFactory
	                .newInstance()
	                .newDocumentBuilder()
	                .parse(tmxFile);

	        tmxDoc.getDocumentElement().normalize();
	        Element mapElem = tmxDoc.getDocumentElement();

	        // ---- TILESET ----
	        Element tilesetElem = (Element) mapElem
	                .getElementsByTagName("tileset")
	                .item(0);

	        firstGid = Integer.parseInt(tilesetElem.getAttribute("firstgid"));
	        String tsxSource = tilesetElem.getAttribute("source");

	        if (tsxSource != null && !tsxSource.isEmpty()) {
	            loadTSX(new File(tmxFile.getParentFile(), tsxSource).getPath());
	        } else {
	            loadEmbeddedTileset(tilesetElem, tmxFile.getParentFile());
	        }

	        // ---- LAYERS ----
	        NodeList layers = mapElem.getElementsByTagName("layer");

	        for (int i = 0; i < layers.getLength(); i++) {
	            Element layer = (Element) layers.item(i);

	            String name = layer.getAttribute("name").toLowerCase();
	            int width = Integer.parseInt(layer.getAttribute("width"));
	            int height = Integer.parseInt(layer.getAttribute("height"));

	            int[][] data = parseLayerCSV(layer, width, height);

	            if (name.contains("ground")) {
	                groundLayer = data;
	            } else if (name.contains("collision")) {
	                collisionLayer = data;
	            }
	        }

	        if (groundLayer == null) {
	            throw new RuntimeException("Ground layer not found");
	        }
	        if (collisionLayer == null) {
	            throw new RuntimeException("Collision layer not found");
	        }

	        maxRows = groundLayer.length - 1;
	        maxCols = groundLayer[0].length - 1;

	        System.out.println("TMX loaded successfully");

	    } catch (Exception e) {
	        e.printStackTrace();
	    }
	}


	private void loadTSX(String tsxPath) {
	    try {
	        File tsxFile = new File(tsxPath);

	        System.out.println("Loading TSX: " + tsxFile.getAbsolutePath());

	        Document tsxDoc = DocumentBuilderFactory
	                .newInstance()
	                .newDocumentBuilder()
	                .parse(tsxFile);

	        tsxDoc.getDocumentElement().normalize();

	        Element tilesetElem = tsxDoc.getDocumentElement();
	        Element imageElem = (Element) tilesetElem
	                .getElementsByTagName("image")
	                .item(0);

	        String imageSource = imageElem.getAttribute("source");

	        File imageFile = new File(tsxFile.getParentFile(), imageSource);

	        System.out.println("Resolved tileset image path: " + imageFile.getAbsolutePath());

	        if (!imageFile.exists()) {
	            throw new RuntimeException("Tileset image NOT FOUND: " + imageFile.getAbsolutePath());
	        }

	        tileset = ImageIO.read(imageFile);
	        tilesetCols = tileset.getWidth() / TILE_WIDTH;

	        System.out.println("Tileset loaded successfully");

	    } catch (Exception e) {
	        e.printStackTrace();
	    }
	}


	private void loadEmbeddedTileset(Element tilesetElem, File tmxDir) {
	    try {
	        Element imageElem = (Element) tilesetElem
	                .getElementsByTagName("image")
	                .item(0);

	        String imageSource = imageElem.getAttribute("source");

	        File imageFile = new File(tmxDir, imageSource);

	        if (!imageFile.exists()) {
	            throw new RuntimeException("Tileset image not found: " + imageFile.getPath());
	        }

	        tileset = ImageIO.read(imageFile);
	        tilesetCols = tileset.getWidth() / TILE_WIDTH;

	    } catch (Exception e) {
	        e.printStackTrace();
	    }
	}

	        
	
	private int[][] parseLayerCSV(Element layer, int width, int height) {
	    Element dataElem = (Element) layer
	            .getElementsByTagName("data")
	            .item(0);

	    String encoding = dataElem.getAttribute("encoding");
	    if (!"csv".equalsIgnoreCase(encoding)) {
	        throw new RuntimeException("Only CSV TMX encoding supported");
	    }

	    String[] tokens = dataElem.getTextContent()
	            .trim()
	            .split(",");

	    int[][] result = new int[height][width];

	    for (int row = 0; row < height; row++) {
	        for (int col = 0; col < width; col++) {
	            int index = row * width + col;

	            long rawGid = Long.parseLong(tokens[index].trim());
	            int gid = (int) (rawGid & 0x1FFFFFFF);

	            result[row][col] = gid;
	        }
	    }
	    return result;
	}




	private BufferedImage getTileImage(int gid) {
	    if (gid == 0) return null;

	    if (tileCache.containsKey(gid)) {
	        return (BufferedImage) tileCache.get(gid);
	    }

	    int localId = gid - firstGid;
	    int x = (localId % tilesetCols) * TILE_WIDTH;
	    int y = (localId / tilesetCols) * TILE_HEIGHT;

	    BufferedImage tile = tileset.getSubimage(x, y, TILE_WIDTH, TILE_HEIGHT);
	    tileCache.put(gid, tile);
	    return tile;
	}



	@Override
	public Tile getTile(int col, int row) {
	    if (row < 0 || row > maxRows || col < 0 || col > maxCols) {
	        return null;
	    }

	    int gid = groundLayer[row][col];
	    if (gid == 0) return null;

	    BufferedImage image = getTileImage(gid);

	    int x = col * TILE_WIDTH;
	    int y = row * TILE_HEIGHT;

	    return new Tile(image, x, y, TILE_WIDTH, TILE_HEIGHT, false);
	}

	

	@Override
	public int getCol(double x) {
		int col = 0;
		col = (int) (x / TILE_WIDTH);
		if (x < 0) {
			return col - 1;
		}
		else {
			return col;
		}
	}

	@Override
	public int getRow(double y) {
		int row = 0;

		row = (int) (y / TILE_HEIGHT);
		if (y < 0) {
			return row - 1;
		}
		else {
			return row;
		}
	}
	

	public ArrayList<DisplayableSprite> getBarriers() {
	    ArrayList<DisplayableSprite> barriers = new ArrayList<>();

	    for (int row = 0; row < collisionLayer.length; row++) {
	        for (int col = 0; col < collisionLayer[row].length; col++) {
	            if (collisionLayer[row][col] > 0) {
	                barriers.add(new BarrierSprite(
	                        col * TILE_WIDTH,
	                        row * TILE_HEIGHT,
	                        (col + 1) * TILE_WIDTH,
	                        (row + 1) * TILE_HEIGHT,
	                        false
	                ));
	            }
	        }
	    }
	    return barriers;
	}


	@Override
	public double getShiftX() {
		return 0;
	}

	@Override
	public double getShiftY() {
		return 0;
	}

	@Override
	public void setShiftX(double shiftX) {		
	}

	@Override
	public void setShiftY(double shiftY) {	
	}

}
