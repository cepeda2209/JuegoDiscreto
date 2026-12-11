# Mesa de Póker

Desde el mapa, entra en Ruleta, resuelve la ronda y viaja a Póker cuando puedas pagar la entrada. La fábrica del casino crea una mesa real de cada juego.

## Leer el enfrentamiento

Al continuar, el reparto muestra la tercera carta del jugador y la comunitaria. Después se voltean las cartas autorizadas de la casa. Con movimiento reducido se presenta directamente la mesa final. **Saltar reparto** adelanta únicamente la animación.

La mesa conserva las cartas repartidas. La franja dorada inferior marca la selección del jugador y la celeste superior la de la casa. Una comunitaria puede llevar ambas. El panel junto al tapete reúne las tres cartas de cada participante, la categoría y el resultado. Las manos empatadas reciben el mismo énfasis. Al retirarse, la casa permanece cubierta.

Al ganar o perder, la revelación de cartas da paso automáticamente a una presentación a pantalla completa. El personaje y su mascota reaccionan junto a las dos combinaciones, la explicación del resultado, el premio y el saldo. **Ver resumen** permite verla de nuevo desde la mesa. En empate o retirada abre el recibo. **Volver a las cartas** cierra el recibo y **Volver al mapa** sale de la mesa. Estas acciones pertenecen a la presentación.

![Ronda activa de Póker a 1280 × 720](mesa.png)

![Cartas reveladas y comparación a 1280 × 720](enfrentamiento.png)

![Resumen de una victoria de Póker a 1280 × 720](resumen.png)

## Datos utilizados

La vista de dominio publica las cartas mediante los identificadores player.card.N, house.card.N y community.card.N. Para cada participante publica la categoría y tres referencias a cartas en sus marcadores best.0, best.1 y best.2. PokerHandCaption utiliza solo esas cartas para escribir la explicación. El ganador y el pago proceden de la sesión.

## Ejecutar y verificar

Desde la raíz del proyecto con un JDK 21:

```powershell
.\gradlew.bat :lwjgl3:run
.\gradlew.bat :domain:test :core:test build
.\tools\poker-visual-test\run.ps1
```

El lanzador de pruebas recorre Ruleta y Póker con la fábrica del casino. Activa **Continuar**, abre y cierra el resumen y verifica que se conserva el estado de la sesión antes de volver al mapa. Genera capturas OpenGL de la mano inicial y del enfrentamiento en seis resoluciones dentro de build/poker-captures. La semilla de sesión varía entre ejecuciones. El lanzador desactiva el audio.
