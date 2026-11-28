package world;

import entidades.Player;
import main.Game;

public class CameraTopDown {

	// VARIAVEIS DA CAMERA
	public int x, y;
	
	private int mapaWidth;
	private int mapaHeight;
	
	public CameraTopDown(int mapaWidth, int mapaHeight) {
		
		this.mapaWidth = mapaWidth;
		this.mapaHeight = mapaHeight;
		
		x = 0;
		y = 0;
		
	}
	
	public void tick(Player player) {
		
		// CENTRALIZA A CÂMERA NO PLAYER
		x = player.getX() + player.getWidth() / 2 - Game.CANVASWIDTH / 2;
		y = player.getY() + player.getHeight() / 2 - Game.CANVASHEIGHT / 2;
		
		// LIMIETE A CÂMERA NAS BORDAS DO MAPA
		// LIMIETE ESQUERDO
		if(x < 0) {
			x = 0;
		}
		
		// LIMITE SUPERIOR
		if (y < 0 ) {
			y = 0;
		} 
		
		// LIMITE DIREITO
		if (x > mapaWidth - Game.CANVASWIDTH) {
			x = mapaWidth - Game.CANVASWIDTH;
		}
		
		// LIMITE INFERIOR
		if (y > mapaHeight - Game.CANVASHEIGHT) {
			y = mapaHeight - Game.CANVASHEIGHT;
		}
		
		
	}

	public double getRenderX(Player player) {
		return engine.EscalaPixel.alinhar(Math.max(0, Math.min(Math.max(0, mapaWidth - Game.CANVASWIDTH),
				Game.getJogadorVisualX(player) + player.getWidth() / 2.0 - Game.CANVASWIDTH / 2.0)),
				Game.getEscalaApresentacao());
	}

	public double getRenderY(Player player) {
		return engine.EscalaPixel.alinhar(Math.max(0, Math.min(Math.max(0, mapaHeight - Game.CANVASHEIGHT),
				Game.getJogadorVisualY(player) + player.getHeight() / 2.0 - Game.CANVASHEIGHT / 2.0)),
				Game.getEscalaApresentacao());
	}
	
}
