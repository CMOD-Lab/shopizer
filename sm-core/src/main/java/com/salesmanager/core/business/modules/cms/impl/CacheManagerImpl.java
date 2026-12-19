package com.salesmanager.core.business.modules.cms.impl;

import javax.security.auth.Subject;

import org.infinispan.Cache;
import org.infinispan.security.Security;
import org.infinispan.configuration.cache.Configuration;
import org.infinispan.configuration.cache.ConfigurationBuilder;
import org.infinispan.manager.EmbeddedCacheManager;
import org.infinispan.tree.TreeCache;
import org.infinispan.tree.TreeCacheFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class CacheManagerImpl implements CacheManager {

  private static final Logger LOGGER = LoggerFactory.getLogger(CacheManagerImpl.class);

  //private static final String LOCATION_PROPERTIES = "location";

  protected String location = null;

  @SuppressWarnings("rawtypes")
  private TreeCache treeCache = null;

  @SuppressWarnings("unchecked")
  protected void init(String namedCache, String locationFolder) {


    // Infinispan 9.4 calls Subject.getSubject(context) when the manager and
    // caches start, which the JDK cannot service without a SecurityManager on
    // Java 17+; run the start under an explicit subject instead (mirrors the
    // Security.doAs contract).
    try {
      Security.doAs(new Subject(), (java.security.PrivilegedAction<Void>) () -> {
        initInner(namedCache, locationFolder);
        return null;
      });
    } catch (Exception e) {
      LOGGER.error("Error while instantiating CmsImageFileManager", e);
    }

  }

  private void initInner(String namedCache, String locationFolder) {
    try {

      this.location = locationFolder;
      // manager = new DefaultCacheManager(repositoryFileName);

      VendorCacheManager manager = VendorCacheManager.getInstance();

      if (manager == null) {
        LOGGER.error("CacheManager is null");
        return;
      }
      
      TreeCacheFactory f = null;
      
      
/*      @SuppressWarnings("rawtypes")
      Cache c = manager.getManager().getCache(namedCache);
      
      if(c != null) {
    	  f = new TreeCacheFactory();
    	  treeCache = f.createTreeCache(c);
    	  //this.treeCache = (TreeCache)c;
    	  return;
      }*/
      
      
      Configuration config = new ConfigurationBuilder()
    		   .persistence().passivation(false)
    		   .addSingleFileStore()
    		   .segmented(false)
    		   .location(location).async().enable()
    		   .preload(false).shared(false)
    		   .invocationBatching().enable()
    		   .build();
      
      manager.getManager().defineConfiguration(namedCache, config);

      final Cache<String, String> cache = manager.getManager().getCache(namedCache);
      
      f = new TreeCacheFactory();
      treeCache = f.createTreeCache(cache);
      cache.start();

      LOGGER.debug("CMS started");



    } catch (Exception e) {
      LOGGER.error("Error while instantiating CmsImageFileManager", e);
    } finally {

    }



  }

  public EmbeddedCacheManager getManager() {
    return VendorCacheManager.getInstance().getManager();
  }

  @SuppressWarnings("rawtypes")
  public TreeCache getTreeCache() {
    return treeCache;
  }



}
