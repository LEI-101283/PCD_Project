package iscot.server;

import iscot.events.Event;

public class upgradeFilaB {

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

	// Tempo máximo de espera por confirmações (ms). Reduzido para testes.
	private static final int WAIT_PERIOD_MS = 2000;

	// Flag para terminar a thread gestora (shutdown limpo)
	private volatile boolean running = true;

	public upgradeFilaB(String topicName, int capacity) {
		this.topicName = topicName;
		this.fila = new FilaBloqueante<>(capacity);
		iniciarGestorFila();
	}

	/**
	 * Regista um novo cliente interessado neste tópico.
	 *
	 * CORREÇÃO (#5): se já existe um evento à cabeça (cabecaPronta != null), o novo
	 * subscritor NÃO vai consumi-lo via consumirProximo (porque começa a ler a partir
	 * do próximo). Por isso tem de fazer countdown IMEDIATAMENTE nesse latch, senão o
	 * gestor fica à espera dele até ao timeout.
	 *
	 * @return o evento atual (se existir) para o cliente começar a ler a partir do próximo
	 */
	public synchronized EventEntry registarSubscritor() {
		numSubscribers++;

		// O novo subscritor "salta" o evento atual — confirma-o já para não bloquear o gestor
		if (cabecaPronta != null && cabecaPronta.latch != null) {
			cabecaPronta.latch.countdown();
		}

		notifyAll();
		return cabecaPronta;
	}

	public synchronized void removerSubscritor() {
		if (numSubscribers > 0) {
			numSubscribers--;
		}
		// Se o cliente que saiu ainda devia countdown no latch atual, já não o fará.
		// O timeout no await do gestor resolve isto (espera até WAIT_PERIOD_MS).
		notifyAll();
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
	 * Cada thread de envio de cliente chama este método para obter o próximo evento novo.
	 */
	public synchronized EventEntry consumirProximo(EventEntry ultimoLido) throws InterruptedException {
		while (running && (cabecaPronta == null || cabecaPronta == ultimoLido)) {
			wait();
		}
		if (!running) {
			return null;
		}
		return cabecaPronta;
	}

	/**
	 * Termina a thread gestora e acorda todos os consumidores bloqueados.
	 */
	public synchronized void shutdown() {
		running = false;
		notifyAll();
	}

	/**
	 * Thread gestora: espreita a cabeça da FilaBloqueante, espera que todos leiam e
	 * só depois remove o evento com take().
	 */
	private void iniciarGestorFila() {
		Thread manager = new Thread(() -> {
			while (running) {
				try {
					// 1. Espreita o próximo evento (bloqueia na FilaBloqueante se estiver vazia)
					EventEntry proximo = fila.peek();
					if (proximo == null || !running) {
						break;
					}

					// 2. Prepara o latch com o número atual de subscritores e avisa-os
					synchronized (this) {
						while (numSubscribers == 0 && running) {
							wait();
						}
						if (!running) {
							break;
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
						notifyAll();
					}
					fila.take(); // descarta a cabeça (já foi consumida por todos ou timeout)

				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					break;
				}
			}
			System.out.println("[" + topicName + "] Gestor terminado.");
		});
		manager.setDaemon(true);
		manager.start();
	}
}