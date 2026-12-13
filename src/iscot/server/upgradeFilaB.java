package iscot.server;

import iscot.events.Event;

public class upgradeFilaB {

	//uma fila que recebe um nome e a capaciade, e dentro dessa fila tem uma classe que usa um event entry

	public static class EventEntry {
		public final Event event;
		public ModifiedCountdownLatch latch;

		public EventEntry(Event event) {
			this.event = event;
		}
	}

	private final String topicName;
	private final FilaBloqueante<EventEntry> fila;

	private int numSubscribers = 0;
	private EventEntry cabecaPronta = null;

	private static final int WAIT_PERIOD_MS = 5000;

	public upgradeFilaB(String topicName, int capacity) {
			this.topicName = topicName;
			this.fila = new FilaBloqueante<>(capacity);
			iniciarGestorFila();
		}

	/**
	 * Regista um novo cliente interessado neste tópico. Devolve o evento atual (se
	 * existir) para o cliente começar a ler a partir do próximo.
	 */
	public synchronized EventEntry registarSubscritor() {
		numSubscribers++;
		notifyAll();
		return cabecaPronta;
	}

	public synchronized void removerSubscritor() {
		if (numSubscribers > 0) {
			numSubscribers--;
		}
	}

	/**
	 * Produtores (Sensores ou Decisores) colocam o evento na FilaBloqueante.
	 */
	public void publicar(Event event) {
		try {
			fila.put(new EventEntry(event));
			System.out.println("[" + topicName + "] Evento publicado: " + event);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * Cada thread de envio de cliente chama este método para obter o próximo evento
	 * novo.
	 */
	public synchronized EventEntry consumirProximo(EventEntry ultimoLido) throws InterruptedException {
		while (cabecaPronta == null || cabecaPronta == ultimoLido) {
			wait();
		}
		return cabecaPronta;
	}

	/**
	 * Thread gestora: espreita a cabeça da FilaBloqueante, espera que todos leiam e
	 * só depois remove o evento com take().
	 */
	private void iniciarGestorFila() {
		Thread manager = new Thread(() -> {
			while (true) {
				try {
					// 1. Espreita o próximo evento (bloqueia na FilaBloqueante se estiver vazia)
					EventEntry proximo = fila.peek();

					// 2. Prepara o latch com o número atual de subscritores e avisa-os
					synchronized (this) {
						while (numSubscribers == 0) {
							wait();
						}
						proximo.latch = new ModifiedCountdownLatch(numSubscribers);
						cabecaPronta = proximo;
						notifyAll();
					}

					// 3. Aguarda que todos confirmem o envio (ou expire o timeout)
					proximo.latch.await(WAIT_PERIOD_MS);

					// 4. Limpa a referência e remove finalmente o evento da FilaBloqueante
					synchronized (this) {
						cabecaPronta = null;
					}
					fila.take();

				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					break;
				}
			}
		});
		manager.setDaemon(true);
		manager.start();
	}

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
