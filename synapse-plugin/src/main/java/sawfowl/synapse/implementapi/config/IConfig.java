package sawfowl.synapse.implementapi.config;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.loader.ConfigurationLoader;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

import io.leangen.geantyref.TypeToken;

import sawfowl.synapse.api.config.Config;
import sawfowl.synapse.api.config.ConfigTypes;
import sawfowl.synapse.api.config.ReferencedConfig;
import sawfowl.synapse.implementapi.services.IConfigurationService;

public class IConfig implements Config {

	public static final IConfig create(Path configDir, String name, ConfigTypes configType, TypeSerializerCollection serializers) {
		return new IConfig(configDir, name, configType, serializers);
	}

	private final ConfigTypes type;
	private ConfigurationNode node;
	private ConfigurationLoader<? extends ConfigurationNode> loader;
	private ReferencedConfig<?> referenced;
	private Path path;
	private String name;
	protected TypeSerializerCollection serializers;

	protected IConfig(Path configDir, String name, ConfigTypes configType, TypeSerializerCollection serializers) {
		this.path = configDir.resolve(name + configType.toString());
		this.type = configType;
		this.name = name;
		this.serializers = serializers;
		if(!(this instanceof IReferencedConfig)) load();
	}

	@Override
	public Path getPath() {
		return path;
	}

	@Override
	public ConfigTypes getType() {
		return type;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <N extends ConfigurationNode> N getRootNode() {
		return (N) node;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <N extends ConfigurationNode, L extends ConfigurationLoader<N>> L getLoader() {
		return (L) loader;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T, O extends ReferencedConfig<T>> O toReference(T config) {
		Objects.requireNonNull(config);
		return (O) (referenced == null ? (referenced = IReferencedConfig.create(path.getParent(), getName(), type, serializers, config)) : referenced);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T, O extends ReferencedConfig<T>> O toReference(Class<T> config) {
		Objects.requireNonNull(config);
		return (O) (referenced == null ? (referenced = IReferencedConfig.create(path.getParent(), getName(), type, serializers, config)) : referenced);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T, O extends ReferencedConfig<T>> O toReference() {
		return (O) referenced;
	}

	@Override
	public <T> boolean addIfNotExist(T object, @Nullable String comment, TypeToken<T> token, Object... path) {
		Objects.requireNonNull(object);
		Objects.requireNonNull(token);
		return NodeDefaults.addIfNotExist(getRootNode(), comment, path, node -> node.set(token, object));
	}

	@Override
	public <T> boolean addIfNotExist(T object, @Nullable String comment, Object... path) {
		Objects.requireNonNull(object);
		return NodeDefaults.addIfNotExist(getRootNode(), comment, path, node -> node.set(object.getClass(), object));
	}

	@Override
	public <T> boolean addIfNotExist(List<T> object, @Nullable String comment, TypeToken<T> token, Object... path) {
		Objects.requireNonNull(object);
		Objects.requireNonNull(token);
		return NodeDefaults.addIfNotExist(getRootNode(), comment, path, node -> node.setList(token, object));
	}

	@Override
	public <T> boolean addIfNotExist(Class<T> clazz, List<T> object, @Nullable String comment, Object... path) {
		Objects.requireNonNull(object);
		Objects.requireNonNull(clazz);
		return NodeDefaults.addIfNotExist(getRootNode(), comment, path, node -> node.setList(clazz, object));
	}

	@Override
	public void addSerializers(TypeSerializerCollection collection) {
		if(serializers == null) {
			serializers = collection;
		} else serializers = serializers.childBuilder().registerAll(collection).build();
		try {
			loader = selectLoader();
			node = loader.load();
		} catch (ConfigurateException e) {
			e.printStackTrace();
		}
	}

	@Override
	public boolean fileExist() {
		return path.toFile().exists();
	}

	@Override
	public boolean hasReferenced() {
		return referenced != null;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <C extends Config> C load() {
		try {
			if(loader == null) loader = selectLoader();
			node = loader.load();
		} catch (ConfigurateException e) {
			e.printStackTrace();
		}
		removeOther();
		return (C) this;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <C extends Config> C save() {
		try {
			loader.save(node);
		} catch (ConfigurateException e) {
			e.printStackTrace();
		}
		return (C) this;
	}

	<T, C extends ConfigurationNode> ConfigurationLoader<C> selectLoader() {
		return IConfigurationService.getInstance().createConfigLoader(path, type, serializers);
	}

	@SuppressWarnings("unchecked")
	protected void removeOther() {
		for(var file : path.getParent().toFile().listFiles()) {
			if(file.getName().contains(name) && !file.getName().contains(type.toString())) {
				var old = IConfigurationService.getInstance().createConfigLoader(file.toPath(), ConfigTypes.getTypeByExtension(ConfigTypes.getExtension(file.getName())), serializers);
				try {
					var root = old.load();
					if(this instanceof IReferencedConfig referenced) {
						updateFromOldReferenced(file, old, referenced);
					} else loader.save(root);;
				} catch (ConfigurateException e) {
					e.printStackTrace();
				} finally {
					if(!file.delete()) file.deleteOnExit();
				}
			}
		}
	}

	private <T> void updateFromOldReferenced(File file, ConfigurationLoader<ConfigurationNode> old, IReferencedConfig<T, ConfigurationNode> current) {
		try {
			var configurationReference = old.loadToReference();
			var valueReference = configurationReference.referenceTo(current.getConfigClassType());
			current.getValueReference().setAndSave(valueReference.get());
		} catch (ConfigurateException e) {
			// ignore
		}
	}

	protected String getName() {
		return name;
	}

}
