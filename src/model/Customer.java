package model;

import model.Enums.*;

/** Customer adalah User dengan role CUSTOMER. */
public class Customer extends User {
    public Customer(String id, String fullName, String email, String phone, String address,
                    String passwordHash, String salt) {
        super(id, fullName, email, phone, address, passwordHash, salt, Role.CUSTOMER);
    }
}
