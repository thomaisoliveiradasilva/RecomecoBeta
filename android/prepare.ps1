param([string]$stage,[string]$platform)
$root = (Resolve-Path "$PSScriptRoot/../src").Path
$generated = Join-Path $stage "generated"
foreach ($file in Get-ChildItem $root -Recurse -Filter *.java) {
 if ($file.Name -in 'XboxController.java','XboxRuntime.java','ApresentadorQuadro.java','EfeitoSonoro.java') {continue}
 $t=[IO.File]::ReadAllText($file.FullName)
 if ($file.Name -eq 'Game.java') {
  $t=$t -replace ' extends Canvas','' -replace '(?m)^.*(import javax.swing|import java.awt.(Canvas|Dimension|image.BufferStrategy|GraphicsConfiguration|Insets|Toolkit|event.KeyAdapter)|ApresentadorQuadro|JFrame jframe|GraphicsConfiguration monitorAtual|initFrame\(\);).*$', ''
  $t=$t -replace '(?s)addKeyListener\(keyboard\);.*?private boolean processarAcaoMenu', 'quadroFinal = new BufferedImage(640,360,2);
 }
 private void prepararTecladoParaMenu(){keyboard.prepararTrocaDeMenu(player);}
 private boolean processarAcaoMenu'
  $t=$t -replace '(?s)private PixelViewport calcularAreaDeApresentacao.*?private void configurarPixels','private void configurarPixels'
  $t=$t -replace '(?s)public void initFrame.*?public void mousePressed','public void mousePressed'
  $t=$t -replace '(?s)\s*\}\);\s*addMouseWheelListener.*?public void mouseMoved',' public void mouseMoved'
  $t=$t -replace '(?s)\s*\}\);\s*}\s*private Graphics2D criarGraphicsDoFundo',' private Graphics2D criarGraphicsDoFundo'
  $t=$t.Replace('@Override','').Replace('requestFocusInWindow();','').Replace('java.awt.event.MouseEvent evento','int mx,int my,int button').Replace('evento.getButton()', 'button').Replace('java.awt.event.MouseEvent.BUTTON1','1').Replace('java.awt.event.MouseEvent.BUTTON3','3').Replace('converterMouseParaTela(evento)','(inventoryMenu != null && !estudoMesa.estaAtivo() ? inventoryMenu.converterMouseMenu(mx,my) : new java.awt.Point(mx,my))').Replace('mouseMoved(evento)','mouseMoved(mx,my,button)')
  $t=$t -replace '(?s)public void render\(\).*?private void desenharCamada','public void render(){desenharQuadro();}
 public android.graphics.Bitmap frame(){return quadroFinal.bitmap;}
 private void desenharCamada'
  $t=$t -replace '(?s)private void apresentar\(BufferStrategy.*','}'
  $t=$t.Replace('System.exit(0);','port.Host.exit();')
 }
 if ($file.Name -eq 'Audio.java'){
  $t=$t -replace '(?m)^.*(import javax.sound|private static Clip).*$', '' -replace '(?s)void carregar\(\).*?COLETAR.fechar\(\);','void carregar(){}
 public static synchronized void fechar(){COLETAR.fechar();'
 }
 $t=$t.Replace('java.awt','port').Replace('javax.imageio.ImageIO','port.ImageIO').Replace('getClass().getResource(','(').Replace('javax.swing.Timer','port.Timer')
 $t=$t.Replace('Math.clamp(','port.Host.clamp(').Replace('.getFirst()', '.get(0)').Replace('rota.removeLast()', 'rota.remove(rota.size()-1)').Replace('.toList()', '.collect(java.util.stream.Collectors.toList())')
 $t=$t -creplace '(java.util.)?\bList.of\(', 'java.util.Arrays.asList(' -creplace '(java.util.)?\bList.copyOf\(', 'new java.util.ArrayList<>('
 $t=$t.Replace('Path.of(System.getProperty("user.home")','java.nio.file.Paths.get(port.Host.context.getFilesDir().getAbsolutePath()')
 if ($file.Name -eq 'MenuInicial.java'){
  $t=$t.Replace('public void receberTecla','public void toque(int n){selecionado=n;receberTecla(KeyEvent.VK_J);} public void receberTecla').Replace('W/S ou setas: selecionar | J / A: confirmar','Toque em uma opção para começar')
 }
 $t=$t.Replace('apoios.toArray(Rectangle[]::new)','apoios.toArray(new Rectangle[0])')
 $t=$t.Replace('plataformas.addFirst(', 'plataformas.add(0, ')
 # Android não oferece SwitchBootstraps. Preserve as expressões de cada caso.
 if ($file.Name -in 'Player.java','Missao.java'){
  $t=[regex]::Replace($t,'(?s)= switch \((objeto|projeto)\) \{((?:(?!default ->).)*?)\s+case null, default -> ([^;]+);\s*\};|= switch \((objeto|projeto)\) \{(.*?)\s+default -> ([^;]+);\s*\};',{
    param($match)
    $i=if($match.Groups[1].Success){1}else{4}
    $val=$match.Groups[$i].Value
    $cases=$match.Groups[$i+1].Value -creplace 'case ([\w.]+) (\w+) (?:when (.*?) )?-> ', ($val+' instanceof $1 $2 && ($3) ? ')
    $cases=$cases.Replace(' && ()','') -replace ';(?=\s*(?:objeto|projeto) instanceof |$)', ' : '
    return '='+$cases+$match.Groups[$i+2].Value+';'
  })
 }
 $t=$t.Replace('return switch (motorInstalado) {','return motorInstalado == null ? 0 : switch (motorInstalado) {').Replace('case null -> 0;','').Replace('Math.ceilDiv(receitas.size(), RECEITAS_POR_LINHA)','((receitas.size()+RECEITAS_POR_LINHA-1)/RECEITAS_POR_LINHA)').Replace('Math.ceilDiv(liga.materiais.length, 2)','((liga.materiais.length+1)/2)')
 $t=$t.Replace('!linha.isEmpty()', 'linha.length() > 0')
 $t=$t.Replace('Math.floorMod(', 'port.Host.mod(')
 $path=Join-Path $generated $file.FullName.Substring($root.Length+1)
 [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($path))
 [IO.File]::WriteAllText($path,$t)
}

$sources=@(Get-ChildItem $generated,"$PSScriptRoot/full" -Recurse -Filter *.java | ForEach-Object FullName)
$classes=Join-Path $stage "classes"
[void][IO.Directory]::CreateDirectory($classes)
& javac --release 17 -encoding UTF-8 -Xmaxerrs 1000 -cp $platform -d $classes @sources
if ($LASTEXITCODE) {throw 'Compilação Android falhou'}