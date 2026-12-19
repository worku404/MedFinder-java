package medfinder.service;

import medfinder.model.User;

/**
 * Stores the current user's session information.
 */
public class Session {

    private User currentUser;
    private String district;

    /**
     * Returns the currently logged-in user.
     *
     * @return the current user, or null if nobody is logged in
     */
    public User currentUser() {
        return currentUser;
    }

    /**
     * Sets the currently logged-in user.
     *
     * @param user the user to store
     */
    public void setUser(User user) {
        currentUser = user;
    }

    /**
     * Clears the currently logged-in user.
     */
    public void clear() {
        currentUser = null;
    }

    /**
     * Returns the selected customer district.
     *
     * @return the selected district, or null if none is selected
     */
    public String district() {
        return district;
    }

    /**
     * Sets the selected customer district.
     *
     * @param district the district to store
     */
    public void setDistrict(String district) {
        this.district = district;
    }

    /**
     * Clears the selected customer district.
     */
    public void clearDistrict() {
        district = null;
    }
}