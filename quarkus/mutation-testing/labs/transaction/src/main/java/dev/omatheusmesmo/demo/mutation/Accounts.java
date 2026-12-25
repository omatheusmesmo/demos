package dev.omatheusmesmo.demo.mutation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class Accounts {

    private final DataSource database;

    Accounts(DataSource database) {
        this.database = database;
    }

    public void open(String owner, int balance) {
        try (Connection connection = database.getConnection();
                PreparedStatement account = connection.prepareStatement("merge into account values (?, ?)")) {
            account.setString(1, owner);
            account.setInt(2, balance);
            account.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public int balance(String owner) {
        try (Connection connection = database.getConnection();
                PreparedStatement query = connection.prepareStatement("select balance from account where owner = ?")) {
            query.setString(1, owner);
            try (ResultSet result = query.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void add(String owner, int amount) {
        try (Connection connection = database.getConnection();
                PreparedStatement update = connection
                        .prepareStatement("update account set balance = balance + ? where owner = ?")) {
            update.setInt(1, amount);
            update.setString(2, owner);
            if (update.executeUpdate() == 0) {
                throw new IllegalArgumentException("No account for " + owner);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
