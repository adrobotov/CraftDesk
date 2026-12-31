package org.avdrobotov.craftdesk.logic.client;

import org.avdrobotov.craftdesk.data.dao.ClientDao;
import org.avdrobotov.craftdesk.data.model.Client;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис работы со списком клиентов.
 */
public class ClientListService {

    private final ClientDao clientDao;

    /**
     * Строка списка клиентов.
     */
    public record ClientListItem(int id, String name, String phone, String email, String note) {}

    public ClientListService() {
        this(new ClientDao());
    }

    public ClientListService(ClientDao clientDao) {
        this.clientDao = clientDao;
    }

    /**
     * Получить всех клиентов для отображения.
     */
    public List<ClientListItem> findAll() throws SQLException {
        List<Client> clients = clientDao.findAll();
        List<ClientListItem> result = new ArrayList<>();

        for (Client c : clients) {
            result.add(new ClientListItem(
                c.id(),
                c.name(),
                c.phone() != null ? c.phone() : "",
                c.email() != null ? c.email() : "",
                c.note() != null ? c.note() : ""
            ));
        }
        return result;
    }

    /**
     * Удалить клиента.
     */
    public void delete(int clientId) throws SQLException {
        clientDao.delete(clientId);
    }

    /**
     * Сохранить клиента (создание или обновление).
     */
    public int save(String name, String phone, String email, String note) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new SQLException("Название клиента не может быть пустым");
        }
        return clientDao.create(name, phone, email, note);
    }

    /**
     * Обновить клиента.
     */
    public void update(int id, String name, String phone, String email, String note) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new SQLException("Название клиента не может быть пустым");
        }
        clientDao.update(id, name, phone, email, note);
    }

    /**
     * Отфильтровать клиентов по поисковому запросу.
     */
    public List<ClientListItem> filterByQuery(List<ClientListItem> allClients, String query) {
        if (query == null || query.isBlank()) {
            return allClients;
        }
        String lowerQuery = query.toLowerCase();
        List<ClientListItem> result = new ArrayList<>();
        for (ClientListItem client : allClients) {
            if (client.name().toLowerCase().contains(lowerQuery)
                || client.phone().toLowerCase().contains(lowerQuery)
                || client.email().toLowerCase().contains(lowerQuery)) {
                result.add(client);
            }
        }
        return result;
    }
}
