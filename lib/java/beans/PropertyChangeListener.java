package java.beans;

import java.util.EventListener;

// Receives the changes of bound properties (java.beans.PropertyChangeListener).
public interface PropertyChangeListener extends EventListener {
    void propertyChange(PropertyChangeEvent evt);
}
