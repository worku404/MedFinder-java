
package medfinder.service;

import java.util.List;

import medfinder.exception.AuthorizationException;
import medfinder.exception.ValidationException;
import medfinder.logic.PasswordHasher;
import medfinder.model.Administrator;
import medfinder.model.Pharmacist;
import medfinder.model.Role;
import medfinder.model.User;
import medfinder.repository.UserRepository;

/**
 * Handles user registration, login, logout, and access control.
 */
public class AuthService {

    private final UserRepository userRepository;
    private final Session session;

    /**
     * Creates the authentication service with its dependencies.
     *
     * @param userRepository repository used to access users
     * @param session session used to store login information
     */
    public AuthService(UserRepository userRepository, Session session) {
        if (userRepository == null || session == null) {
            throw new IllegalArgumentException(
                    "UserRepository and Session cannot be null.");
        }

        this.userRepository = userRepository;
        this.session = session;
    }

    /**
     * Registers a new pharmacist.
     *
     * @param fullName pharmacist's full name
     * @param email pharmacist's email
     * @param password pharmacist's password
     * @return the registered pharmacist
     */
    public Pharmacist registerPharmacist(
            String fullName, String email, String password) {

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new ValidationException("Full name cannot be empty.");
        }

        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email cannot be empty.");
        }

        String cleanEmail = email.trim();

        int atPosition = cleanEmail.indexOf('@');

        if (atPosition <= 0
                || atPosition != cleanEmail.lastIndexOf('@')
                || cleanEmail.indexOf('.', atPosition) < atPosition + 2
                || cleanEmail.endsWith(".")
                || cleanEmail.contains(" ")) {
            throw new ValidationException("Invalid email address.");
        }

        if (password == null || password.trim().isEmpty()) {
            throw new ValidationException("Password cannot be empty.");
        }

        if (password.length() < 8) {
            throw new ValidationException(
                    "Password must contain at least 8 characters.");
        }

        if (userRepository.findByEmail(cleanEmail) != null) {
            throw new ValidationException("Email is already registered.");
        }

        int id = userRepository.nextId();
        String passwordHash = PasswordHasher.hash(password);

        Pharmacist pharmacist = new Pharmacist(
                id, fullName, cleanEmail, passwordHash);

        userRepository.save(pharmacist);

        return pharmacist;
    }

    /**
     * Logs in a registered user.
     *
     * @param email user's email
     * @param password user's password
     * @return the logged-in user
     */
    public User login(String email, String password) {

        if (email == null || email.trim().isEmpty()
                || password == null) {
            throw new AuthorizationException("Wrong email or password");
        }

        User user = userRepository.findByEmail(email.trim());

        if (user == null
                || !PasswordHasher.verify(
                        password, user.getPasswordHash())) {
            throw new AuthorizationException("Wrong email or password");
        }

        session.setUser(user);

        return user;
    }

    /**
     * Logs out the current user and clears the selected district.
     */
    public void logout() {
        session.clear();
        session.clearDistrict();
    }

    /**
     * Requires the current user to be a pharmacist.
     *
     * @return the current pharmacist
     */
    public Pharmacist requirePharmacist() {

        User currentUser = session.currentUser();

        if (currentUser instanceof Pharmacist pharmacist) {
            return pharmacist;
        }

        throw new AuthorizationException(
                "Pharmacist access is required.");
    }

    /**
     * Requires the current user to be an administrator.
     *
     * @return the current administrator
     */
    public Administrator requireAdministrator() {

        User currentUser = session.currentUser();

        if (currentUser != null
                && currentUser.role() == Role.ADMINISTRATOR) {
            return (Administrator) currentUser;
        }

        throw new AuthorizationException(
                "Administrator access is required.");
    }

    /**
     * Returns all registered users.
     * Only administrators may perform this operation.
     *
     * @return list of pharmacists and administrators
     */
    public List<User> listUsers() {

        requireAdministrator();

        return userRepository.findAll();
    }
}