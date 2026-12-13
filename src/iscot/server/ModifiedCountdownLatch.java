package iscot.server;

/**
 * Sincronizador (baseado no CountDownLatch adaptado às aulas de PCD)
 * que aguarda até que todos os subscritores de um tópico confirmem
 * o envio de um evento, ou até expirar o tempo limite configurado.
 */
public class ModifiedCountdownLatch {

	// Número de confirmações (subscritores) que ainda faltam
	private int count;

	/**
	 * Inicializa o contador com o número total de subscritores ativos.
	 */
	public ModifiedCountdownLatch(int count) {
		this.count = count;
	}

	/**
	 * Decrementa o contador em uma unidade quando um cliente termina o envio.
	 * Se chegar a zero, acorda a thread gestora da fila que está em await().
	 */
	public synchronized void countdown() {
		if (count > 0) {
			count--;
			if (count == 0) {
				notifyAll();
			}
		}
	}

	/**
	 * Bloqueia a thread gestora até o contador chegar a zero ou até
	 * passar o tempo máximo de espera (em milissegundos).
	 */
	public synchronized void await(int waitPeriod) throws InterruptedException {
		long deadline = System.currentTimeMillis() + waitPeriod;
		while (count > 0) {
			long remaining = deadline - System.currentTimeMillis();
			if (remaining <= 0) {
				break; // Expira após o tempo de espera pré-definido
			}
			wait(remaining);
		}
	}
}