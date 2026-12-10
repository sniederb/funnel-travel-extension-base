/*
 * Created on 8 Jan 2019
 */
package ch.want.funnel.extension;

import java.util.Map;
import java.util.SortedMap;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;

import ch.want.funnel.extension.model.ExtensionRuletype;
import ch.want.funnel.extension.model.TripEvent;

public class SettingItem {

    public static final String KEY_FILESTORE = "funnel.environment.filestore";
    /**
     * Settings value will be an absolute URL of the webhook for this extension. Note that all extensions receive a value, but only produces
     * with 'WEBHOOK' setting will eventually be able to process the URL.
     */
    public static final String KEY_OWN_WEBHOOK = "funnel.environment.ownwebhook";
    /**
     * Holds a {@link ExtensionRuletype} as value.
     */
    public static final String KEY_RULETYPE = "funnel.environment.ruletype";
    /**
     * Holds a {@link TripEvent} as value. Is only relevant if {@link #KEY_RULETYPE} has {@link ExtensionRuletype#EVENT}
     */
    public static final String KEY_EVENTTYPE = "funnel.environment.eventtype";
    /**
     * UUID of the extension settings. This should be used if {@link #KEY_ACCOUNT_UUID} might actually hold multiple settings of the same
     * extension type. The setting value type is {@link UUID}.
     */
    public static final String KEY_SETTING_UUID = "funnel.environment.settings-uuid";
    /**
     * Key to retrieve whether or not the extension is running on production. Typically this is used to determine web service endpoints.
     * Value is a boolean
     */
    public static final String KEY_ISPRODUCTION = "funnel.environment.isproduction";
    /**
     * UUID of the extension owning account. The setting value type is {@link UUID}.
     */
    public static final String KEY_ACCOUNT_UUID = "funnel.environment.account-uuid";
    /**
     * Key to retrieve the billing account's default currency. Value will be a string.
     */
    public static final String KEY_ACCOUNT_CURRENCY = "funnel.environment.account-currency";
    /**
     * Key to retrieve the billing account's default locale. Value will be a valid ISO 639 string in the Java format (de_CH).
     */
    public static final String KEY_ACCOUNT_LOCALE = "funnel.environment.account-locale";
    /**
     * Key to retrieve the billing account's code. This can be useful if processing logic is specific to a certain account
     */
    public static final String KEY_ACCOUNT_CODE = "funnel.environment.account-code";
    /**
     * Key to retrieve the comma-separated list of communities associated with the booking.
     */
    public static final String KEY_COMMUNITY_LIST = "funnel.environment.community-list";
    /**
     * Two-letter code of the country the account is based in.
     */
    public static final String KEY_ACCOUNT_COUNTRY = "funnel.environment.account-country";
    private String key;
    private String group;
    private SettingItemValueType valueType = SettingItemValueType.STRING;
    private boolean mandatory;
    private Object defaultValue;
    private SettingItemInheritance inheritance = SettingItemInheritance.ACCOUNT_ONLY;
    private Map<Object, String> options;

    public SettingItem() {
        // default bean c'tor for Jackson
    }

    public SettingItem(final String key) {
        if ((key == null) || key.isEmpty()) {
            throw new IllegalArgumentException("Settings 'key' must not be empty");
        }
        this.key = key;
    }

    public SettingItem(final String key, final SettingItemValueType valueType) {
        this(key);
        if (valueType == null) {
            throw new IllegalArgumentException("Settings 'valueType' must not be null");
        }
        this.valueType = valueType;
    }

    public String getKey() {
        return key;
    }

    public SettingItem setKey(final String key) {
        if ((key == null) || key.isEmpty()) {
            throw new IllegalArgumentException("Settings 'key' must not be empty");
        }
        this.key = key;
        return this;
    }

    /**
     * Setting the same {@link #group} on multiple setting items will result in a grouped display in the funnel.travel UI. Apart from visual
     * representation, the group has no influence on settings. Groups are sorted in alphabetical order (untranslated).
     */
    public String getGroup() {
        return group;
    }

    public SettingItem setGroup(final String group) {
        this.group = group;
        return this;
    }

    public boolean isMandatory() {
        return mandatory;
    }

    public SettingItem setMandatory(final boolean mandatory) {
        this.mandatory = mandatory;
        return this;
    }

    public SettingItemInheritance getInheritance() {
        return inheritance;
    }

    public SettingItem setInheritance(final SettingItemInheritance inheritance) {
        if (inheritance == null) {
            throw new IllegalArgumentException("Settings 'inheritance' must not be null");
        }
        this.inheritance = inheritance;
        return this;
    }

    public Object getDefaultValue() {
        return this.defaultValue;
    }

    public SettingItem setDefaultValue(final Object obj) {
        this.defaultValue = obj;
        return this;
    }

    public SettingItemValueType getValueType() {
        return valueType;
    }

    public SettingItem setValueType(final SettingItemValueType valueType) {
        if (valueType == null) {
            throw new IllegalArgumentException("Settings 'valueType' must not be null");
        }
        this.valueType = valueType;
        return this;
    }

    /**
     * Beware: this will return null if {@link #setOptions(Map)} was never called
     */
    public Map<Object, String> getOptions() {
        return options;
    }

    /**
     * The funnel.travel UI will keep the iteration order of the provided map, with <strong>one exception:</strong> if the keys are
     * numerical, default ECMAScript behavior will iterate in ascending numerical order, even if the keys are passed on as strings.
     *
     * @param options
     */
    @JsonSetter
    public void setOptions(final Map<Object, String> options) {
        this.options = options;
    }

    @Deprecated
    @JsonIgnore
    public void setOptions(final SortedMap<Object, String> options) {
        this.options = options;
    }
}
